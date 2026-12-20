import SwiftUI
import WebKit
import ActivityKit
import Security
import CryptoKit

@main struct PuffcoPhone: App {
    @StateObject private var host = PhoneHost()
    @Environment(\.scenePhase) private var phase
    var body: some Scene {
        WindowGroup {
            Panel(host:host)
                .ignoresSafeArea(.container,edges:.all)
                .onOpenURL { url in
                    if url.scheme=="puffcoplus",let route=url.host { host.route(route) }
                }
                .onReceive(NotificationCenter.default.publisher(for:.control)) { _ in host.route("control") }
                .onReceive(NotificationCenter.default.publisher(for:.endCycle)) { n in
                    if let token = n.object as? String,token==host.session,!token.isEmpty {host.event("stop",token)}
                }
                .onChange(of:phase) { _,next in
                    if next == .active { host.event("active","") }
                    else { host.event("background","");UIApplication.shared.isIdleTimerDisabled=false }
                }
        }
    }
}
struct Panel: View {
    let host:PhoneHost
    @ObservedObject var bluetooth:Bluetooth
    init(host:PhoneHost){self.host=host;self.bluetooth=host.bluetooth}
    var body:some View {
        LocalView(host:host)
            .sheet(isPresented:$bluetooth.picking,onDismiss:bluetooth.cancelledPicker){
                NavigationStack {
                    List {
                        Section {
                            ForEach(bluetooth.options,id:\.identifier) { device in
                                Button { bluetooth.choose(device) } label:{
                                    VStack(alignment:.leading) {
                                        Text(device.name ?? "Peak Pro").font(.headline)
                                        Text(device.identifier.uuidString.suffix(6)).font(.caption).foregroundStyle(.secondary)
                                    }
                                }
                            }
                        } footer: {
                            HStack {ProgressView();Text("Put your Peak Pro in pairing mode and close other connections.")}.padding(.vertical,12)
                        }
                    }.navigationTitle("Choose a device")
                        .toolbar { ToolbarItem(placement:.cancellationAction){Button("Cancel"){bluetooth.reset("Selection cancelled.")}} }
                }
            }
    }
}
struct LocalView:UIViewRepresentable {
    let host:PhoneHost
    func makeUIView(context:Context)->WKWebView {host.makeWebView()}
    func updateUIView(_ uiView:WKWebView,context:Context){}
}
final class PhoneHost:NSObject, ObservableObject, WKScriptMessageHandlerWithReply, WKNavigationDelegate {
    let bluetooth=Bluetooth()
    private weak var web:WKWebView?
    private var activity:Activity<SessionAttributes>?
    private var nextRoute:String?
    private var loaded=false
    private(set) var session=""
    private var hasSession=false
    private var backgroundID:UIBackgroundTaskIdentifier = .invalid
    private let icons:[String?]=[nil,"Pure","Spectrum","Thermal","SmokedGlass","Christmas"]

    func makeWebView()->WKWebView {
        let config=WKWebViewConfiguration()
        config.userContentController.addScriptMessageHandler(self,contentWorld:.page,name:"peak")
        let v=WKWebView(frame:.zero,configuration:config)
        v.scrollView.contentInsetAdjustmentBehavior = .never
        v.scrollView.bounces=false;v.isOpaque=false;v.backgroundColor=UIColor(white:0.08,alpha:1)
        v.navigationDelegate=self;web=v
        bluetooth.send={ [weak self] k,v in self?.event(k,v) }
        if let url=Bundle.main.url(forResource:"index",withExtension:"html",subdirectory:"Web") {
            v.loadFileURL(url,allowingReadAccessTo:url.deletingLastPathComponent())
        }
        for old in Activity<SessionAttributes>.activities { Task { await old.end(nil,dismissalPolicy:.immediate) } }
        return v
    }
    func webView(_ webView:WKWebView,decidePolicyFor action:WKNavigationAction,decisionHandler:@escaping(WKNavigationActionPolicy)->Void){
        guard let url=action.request.url,url.isFileURL,url.lastPathComponent=="index.html",
              url.deletingLastPathComponent().resolvingSymlinksInPath().path==Bundle.main.bundleURL.appendingPathComponent("Web",isDirectory:true).resolvingSymlinksInPath().path else{
            decisionHandler(.cancel);return
        }
        decisionHandler(.allow)
    }
    func webView(_ webView:WKWebView,didFinish navigation:WKNavigation!){
        loaded=true
        if let nextRoute{route(nextRoute)}
        #if targetEnvironment(simulator)
        if ProcessInfo.processInfo.arguments.contains("--interface-test") {
            let script = #"""
            const assert=(x,n)=>{if(!x)throw new Error(n)};
            const button=key=>document.querySelector('[data-do="'+key+'"]');
            const tap=key=>{const b=button(key);assert(b&&!b.disabled,key);b.click()};
            assert(window.webkit.messageHandlers.peak && crypto.subtle,"Missing bridge or crypto");
            assert(document.querySelectorAll("nav button").length===5,"Navigation");
            assert(button("connect")&&!button("start"),"Disconnected guard");
            tap("tab:1");tap("editCurve");tap("pointAdd");
            assert(document.querySelectorAll("[data-y]").length===7,"Edit points");tap("close");
            tap("tab:2");assert(button("refresh").disabled,"Profiles");
            tap("tab:3");tap("sub:1");tap("sub:2");tap("sub:0");
            tap("tab:4");tap("themes");
            const count=document.querySelectorAll('[data-do^="theme:"]').length;
            assert(count>=20,"Palettes");tap("close");
            tap("icons");assert(document.querySelectorAll('[data-do^="icon:"]').length===6,"Icons");tap("close");
            tap("backups");
            for(let i=0;i<20&&!button("setupAuto");i++)await new Promise(f=>setTimeout(f,100));
            assert(button("setupAuto"),"Native schedule info");tap("close");
            tap("tab:0");
            assert(![...document.images].some(i=>i.complete&&!i.naturalWidth),"Image missing");
            assert(document.body.scrollWidth<=window.innerWidth+2,"Horizontal overflow");
            return "PASS five tabs, curve editing, disconnected controls, "+count+" themes, six icons, Web Crypto and native bridge";
            """#
            webView.callAsyncJavaScript(script,arguments:[:],in:nil,in:.page){ result in
                let report:String
                switch result {
                case .success(let value): report=String(describing:value)
                case .failure(let error): report="FAIL "+String(describing:error as NSError)+" "+(error as NSError).userInfo.description
                }
                let folder=FileManager.default.urls(for:.documentDirectory,in:.userDomainMask)[0]
                try? (report+"\n").write(to:folder.appendingPathComponent("Interface.txt"),atomically:true,encoding:.utf8)
            }
        }
        #endif
    }

    func webViewWebContentProcessDidTerminate(_ v:WKWebView){
        loaded=false;bluetooth.reset("Interface interrupted.");endLive()
        UIApplication.shared.isIdleTimerDisabled=false
        v.reload()
    }
    func route(_ name:String){
        guard let index=["control","curves","profiles","analytics","settings"].firstIndex(of:name) else{return}
        if !loaded {nextRoute=name;return}
        nextRoute=nil;event("route",index)
    }
    func event(_ key:String,_ value:Any){
        guard let data=try? JSONSerialization.data(withJSONObject:[key,value]),let encoded=String(data:data,encoding:.utf8) else{return}
        if key=="lost" {endLive();hasSession=false;UIApplication.shared.isIdleTimerDisabled=false}
        if key=="background",hasSession,backgroundID == .invalid {
            backgroundID=UIApplication.shared.beginBackgroundTask(withName:"Confirm session interruption"){[weak self] in self?.endBackground()}
            DispatchQueue.main.asyncAfter(deadline:.now()+10){[weak self] in self?.endBackground()}
        }
        web?.evaluateJavaScript("window.peakEvent?.(..."+encoded+")")
    }
    func endBackground(){
        if backgroundID != .invalid {let token=backgroundID;backgroundID = .invalid;UIApplication.shared.endBackgroundTask(token)}
    }
    func endLive(){
        if let old=activity {Task{await old.end(nil,dismissalPolicy:.immediate)}}
        activity=nil;session=""
    }
    private func state(_ info:[String:Any]){
        let live=info["live"] as? Bool == true
        hasSession=live
        UIApplication.shared.isIdleTimerDisabled=live && UIApplication.shared.applicationState == .active
        guard live,info["show"] as? Bool == true,ActivityAuthorizationInfo().areActivitiesEnabled,
              let token=info["session"] as? String,!token.isEmpty else {endLive();return}
        let f=info["units"] as? Bool == true
        let temp=info["temp"] as? Double ?? -1,level=info["battery"] as? Int ?? -1,left=info["left"] as? Double ?? -1
        let value=SessionAttributes.ContentState(temperature:temp>=0 ? String(format:"%.1f°%@",f ? temp*1.8+32:temp,f ? "F":"C"):"—",remaining:left>=0 ? clock(left):"",battery:level>=0 ? "\(level)%":"—")
        let content=ActivityContent(state:value,staleDate:Date().addingTimeInterval(8))
        if let current=activity,session==token {
            Task {await current.update(content)}
        }else if UIApplication.shared.applicationState == .active {
            endLive()
            let attr=SessionAttributes(token:token,device:info["peer"] as? String ?? "Peak Pro")
            activity=try? Activity.request(attributes:attr,content:content,pushType:nil)
            if activity != nil {session=token}
        }
    }
    func userContentController(_ userContentController:WKUserContentController,didReceive message:WKScriptMessage,replyHandler:@escaping(Any?,String?)->Void){
        guard message.frameInfo.isMainFrame,message.frameInfo.request.url?.isFileURL==true,
              let args=message.body as? [String:Any],let method=args["method"] as? String else{replyHandler(nil,"Invalid origin.");return}
        do{
            switch method{
            case "connect":bluetooth.open(replyHandler);return
            case "disconnect":bluetooth.reset("Disconnected",intentional:true);endLive();hasSession=false;UIApplication.shared.isIdleTimerDisabled=false
            case "packet":try bluetooth.write(args["bytes"] as? [Int] ?? [])
            case "state":state(args)
            case "icon":
                guard let i=args["index"] as? Int,icons.indices.contains(i),UIApplication.shared.supportsAlternateIcons else{throw Issue("App icons unavailable.")}
                UIApplication.shared.setAlternateIconName(icons[i]){error in DispatchQueue.main.async{replyHandler(error==nil,error?.localizedDescription)}}
                return
            case "export","automatic":
                guard let raw=args["base64"] as? String,raw.count<=23000000,let data=Data(base64Encoded:raw) else{throw Issue("Invalid file.")}
                if method=="automatic" {
                    guard !hasSession else{throw Issue("Wait for an idle device.")}
                    try Copies.automatic(data)
                }else{
                    let filename=args["name"] as? String ?? ""
                    try require(filename.range(of:#"^PuffcoPlus[-a-zA-Z0-9.]+\.(json|pplus)$"#,options:.regularExpression) != nil)
                    let url=FileManager.default.temporaryDirectory.appendingPathComponent(filename)
                    try data.write(to:url,options:[.atomic,.completeFileProtection])
                    guard let presenter=web?.window?.rootViewController else{throw Issue("Open Control and retry.")}
                    let share=UIActivityViewController(activityItems:[url],applicationActivities:nil)
                    share.completionWithItemsHandler={_,_,_,_ in try? FileManager.default.removeItem(at:url)}
                    presenter.present(share,animated:true)
                }
            case "schedule":try Copies.configure(days:args["days"] as? Int ?? -1,pass:args["pass"] as? String ?? "")
            case "scheduleInfo":replyHandler(Copies.summary,nil);return
            case "password":replyHandler(try Copies.password(force:args["force"] as? Bool == true) ?? "",nil);return
            default:throw Issue("Unknown request.")
            }
            replyHandler(true,nil)
        }catch{replyHandler(nil,error.localizedDescription)}
    }
}
enum Copies {
    static var prefs:UserDefaults{.standard}
    static var days:Int{prefs.integer(forKey:"days")}
    static var summary:String{
        guard days>0 else{return "Off"}
        let last=(prefs.object(forKey:"copied") as? Date)?.formatted() ?? "None yet"
        return (days==7 ? "Weekly":"Daily")+" when open and idle. Last verified copy · "+last
    }
    static var query:[String:Any]{[kSecClass as String:kSecClassGenericPassword,kSecAttrService as String:Bundle.main.bundleIdentifier ?? "PuffcoPlus",kSecAttrAccount as String:"file-password"]}
    static func configure(days:Int,pass:String)throws {
        try require([0,1,7].contains(days))
        if days==0{
            let result=SecItemDelete(query as CFDictionary)
            try require(result==errSecSuccess||result==errSecItemNotFound,"Unable to remove saved password.")
        }else{
            try require((8...256).contains(pass.utf16.count))
            let fields:[String:Any]=[kSecValueData as String:Data(pass.utf8),kSecAttrAccessible as String:kSecAttrAccessibleWhenUnlockedThisDeviceOnly]
            let result=SecItemUpdate(query as CFDictionary,fields as CFDictionary)
            if result==errSecItemNotFound {try require(SecItemAdd(query.merging(fields){_,v in v} as CFDictionary,nil)==errSecSuccess,"Keychain unavailable.")}
            else {try require(result==errSecSuccess,"Couldn’t secure the password.")}
        }
        prefs.set(days,forKey:"days");prefs.removeObject(forKey:"copied")
    }
    static func password(force:Bool)throws ->String?{
        guard days>0 else{return nil}
        if let last=prefs.object(forKey:"copied") as? Date,!force,Date().timeIntervalSince(last)<Double(days)*86400{return nil}
        var request=query;request[kSecReturnData as String]=true
        var result:CFTypeRef?
        try require(SecItemCopyMatching(request as CFDictionary,&result)==errSecSuccess,"Keychain unavailable.")
        return (result as? Data).flatMap{String(data:$0,encoding:.utf8)}
    }
    static func automatic(_ data:Data)throws {
        try require(days>0 && data.starts(with:[80,80,76,85,83,1]) && data.count>50)
        let folder=FileManager.default.urls(for:.documentDirectory,in:.userDomainMask)[0]
        let name="PuffcoPlus-auto-"+UUID().uuidString+".pplus"
        let url=folder.appendingPathComponent(name)
        try data.write(to:url,options:[.atomic,.completeFileProtection])
        let copy=try Data(contentsOf:url)
        try require(copy==data,"Backup verification failed.")
        let digest=Data(SHA256.hash(data:copy)).base64EncodedString()
        var list=prefs.array(forKey:"copies") as? [[String:String]] ?? []
        list.insert(["name":name,"digest":digest],at:0)
        if list.count>5,let item=list.last,let n=item["name"],n.hasPrefix("PuffcoPlus-auto-"),n.hasSuffix(".pplus"),!n.contains("/") {
            let old=folder.appendingPathComponent(n)
            if let size=try? old.resourceValues(forKeys:[.fileSizeKey,.isSymbolicLinkKey]),size.isSymbolicLink==false,(size.fileSize ?? Int.max)<16777216,
               let b=try? Data(contentsOf:old),Data(SHA256.hash(data:b)).base64EncodedString()==item["digest"] {
                try? FileManager.default.removeItem(at:old)
            }
        }
        prefs.set(Array(list.prefix(5)),forKey:"copies");prefs.set(Date(),forKey:"copied")
    }
}

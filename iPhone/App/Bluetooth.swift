import SwiftUI
import CoreBluetooth

/// One selected peripheral and one subscribed transport. The shared controller serialises
/// and correlates Lorax replies, and never retransmits a Start after a missing response.
final class Bluetooth: NSObject, ObservableObject, CBCentralManagerDelegate, CBPeripheralDelegate {
    let serviceID = CBUUID(string:"E276967F-EA8A-478A-A92E-D78F5DD15DD5")
    let txID = CBUUID(string:"60133D5C-5727-4F2C-9697-D842C5292A3C")
    let rxID = CBUUID(string:"8DC5EC05-8F7D-45AD-99DB-3FBDE65DBD9C")
    private var central: CBCentralManager?
    private var peer: CBPeripheral?
    private var tx: CBCharacteristic?
    private var rx: CBCharacteristic?
    private var waiting: ((Any?,String?) -> Void)?
    private var timeout: DispatchWorkItem?
    private var connecting = false
    var send: ((String,Any) -> Void)?
    @Published var picking = false
    @Published var options = [CBPeripheral]()

    func open(_ completion: @escaping (Any?,String?) -> Void) {
        guard waiting == nil, peer == nil else { completion(nil,"Already connected or connecting.");return }
        waiting=completion
        if let manager=central { centralManagerDidUpdateState(manager) }
        else { central=CBCentralManager(delegate:self,queue:.main,options:[CBCentralManagerOptionShowPowerAlertKey:true]) }
        arm(45)
    }
    func arm(_ seconds:Double) {
        timeout?.cancel()
        let item=DispatchWorkItem { [weak self] in
            guard self?.waiting != nil else { return }
            self?.reset("Connection timed out. Check pairing mode.")
        }
        timeout=item
        DispatchQueue.main.asyncAfter(deadline:.now()+seconds,execute:item)
    }
    func centralManagerDidUpdateState(_ central:CBCentralManager) {
        switch central.state {
        case .poweredOn:
            guard waiting != nil, peer == nil else { return }
            options=[];picking=true
            central.scanForPeripherals(withServices:nil,options:[CBCentralManagerScanOptionAllowDuplicatesKey:false])
        case .unknown:break
        case .unauthorized:reset("Allow Bluetooth for Puffco+ in Settings.")
        case .poweredOff:reset("Turn on Bluetooth to connect.")
        default:reset("Bluetooth is unavailable.")
        }
    }
    func centralManager(_ central:CBCentralManager,didDiscover peripheral:CBPeripheral,advertisementData:[String:Any],rssi RSSI:NSNumber) {
        guard picking,waiting != nil,!options.contains(where:{$0.identifier==peripheral.identifier}) else{return}
        let ids=advertisementData[CBAdvertisementDataServiceUUIDsKey] as? [CBUUID] ?? []
        let name=(peripheral.name ?? advertisementData[CBAdvertisementDataLocalNameKey] as? String ?? "").lowercased()
        if ids.contains(serviceID) || name.contains("peak") || name.contains("puffco") { options.append(peripheral) }
    }
    func choose(_ value:CBPeripheral) {
        guard waiting != nil,peer==nil,central?.state == .poweredOn else{return}
        central?.stopScan();peer=value;value.delegate=self;connecting=true;picking=false;arm(18)
        central?.connect(value,options:nil)
    }
    func cancelledPicker(){ if peer==nil && waiting != nil {reset("Selection cancelled.")} }
    func reset(_ message:String, intentional:Bool=false) {
        let old=peer, connected=rx?.isNotifying == true || (peer != nil && waiting==nil)
        peer=nil;tx=nil;rx=nil;connecting=false
        timeout?.cancel();timeout=nil;central?.stopScan()
        let callback=waiting;waiting=nil;picking=false;options=[]
        old?.delegate=nil
        if let old,old.state != .disconnected { central?.cancelPeripheralConnection(old) }
        callback?(nil,message)
        if connected && !intentional {send?("lost",message)}
    }
    func centralManager(_ central:CBCentralManager,didConnect p:CBPeripheral) {
        guard p===peer,connecting else{return}
        connecting=false;p.discoverServices([serviceID])
    }
    func centralManager(_ central:CBCentralManager,didFailToConnect p:CBPeripheral,error:Error?){
        if p===peer {reset("Couldn’t connect. Close other Bluetooth connections and retry.")}
    }
    func centralManager(_ central:CBCentralManager,didDisconnectPeripheral p:CBPeripheral,error:Error?) {
        if p===peer {reset("Connection lost. Check the device.")}
    }
    func peripheral(_ p:CBPeripheral,didDiscoverServices error:Error?) {
        guard p===peer else{return}
        guard error==nil,let service=p.services?.first(where:{$0.uuid==serviceID}) else{reset("This Peak does not expose the supported service.");return}
        p.discoverCharacteristics([txID,rxID],for:service)
    }
    func peripheral(_ p:CBPeripheral,didDiscoverCharacteristicsFor service:CBService,error:Error?) {
        guard p===peer else{return}
        guard error==nil,let t=service.characteristics?.first(where:{$0.uuid==txID}),
              let r=service.characteristics?.first(where:{$0.uuid==rxID}),
              t.properties.contains(.writeWithoutResponse),r.properties.contains(.notify)||r.properties.contains(.indicate),
              p.maximumWriteValueLength(for:.withoutResponse)>=77 else{reset("This connection lacks required Bluetooth features.");return}
        tx=t;rx=r;p.setNotifyValue(true,for:r)
    }
    func peripheral(_ p:CBPeripheral,didUpdateNotificationStateFor ch:CBCharacteristic,error:Error?) {
        guard p===peer,ch===rx else{return}
        guard error==nil,ch.isNotifying else{reset("Unable to subscribe to device readings.");return}
        timeout?.cancel();let callback=waiting;waiting=nil
        callback?(["id":p.identifier.uuidString,"name":p.name ?? "Peak Pro"],nil)
    }
    func peripheral(_ p:CBPeripheral,didUpdateValueFor ch:CBCharacteristic,error:Error?) {
        guard p===peer,ch===rx,error==nil,let data=ch.value,(3...512).contains(data.count) else{return}
        send?("reply",Array(data).map(Int.init))
    }
    func write(_ raw:[Int]) throws {
        guard let p=peer,p.state == .connected,rx?.isNotifying==true,let tx,
              p.canSendWriteWithoutResponse, raw.count<=p.maximumWriteValueLength(for:.withoutResponse) else{
            throw Issue("Bluetooth is busy or unavailable.")
        }
        let packet=try Wire.checked(raw,foreground:UIApplication.shared.applicationState == .active)
        p.writeValue(packet,for:tx,type:.withoutResponse)
    }
}

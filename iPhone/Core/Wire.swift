import Foundation

/// Independent boundary on the native side of the bundled web view. No arbitrary
/// characteristic selection, file offsets, long writes, background starts or firmware writes.
enum Wire {
    static let paths = ["/p/app/stat/id","/p/app/htr/temp","/p/app/stat/elap","/p/app/stat/tott",
        "/p/bat/soc","/p/bat/chg/stat","/p/app/hcs","/p/app/thc/temp","/p/app/thc/time",
        "/p/app/htr/tcmd","/p/app/timo","/p/app/tmpo","/u/app/ui/stlm","/p/app/ltrn/colr",
        "/p/app/ltrn/cmd","/p/app/ltrn/time","/p/app/ltrn/remt"]
    static func profilePath(_ path: String) -> Bool {
        path.range(of: #"^/u/app/hc/[0-3]/(name|temp|time)$"#,options:.regularExpression) != nil
    }
    static func checked(_ raw: [Int], foreground: Bool) throws -> Data {
        try require((3...128).contains(raw.count) && raw.allSatisfy { (0...255).contains($0) })
        let b=raw.map { UInt8($0) }
        try require(b[0] != 0 || b[1] != 0)
        switch b[2] {
        case 0: try require(b.count==3 && foreground)
        case 1: try require(b.count==19 && foreground)
        case 16:
            try require(b.count>7 && Array(b[3..<7]) == [0,0,64,0])
            let path=String(decoding:b[7...],as:UTF8.self)
            try require(paths.contains(path)||profilePath(path))
        case 17:
            try require(b.count>8 && Array(b[3..<6]) == [0,0,0])
            guard let split=b[6...].firstIndex(of:0) else{throw Issue("Missing path.")}
            let path=String(decoding:b[6..<split],as:UTF8.self)
            let value=Array(b.dropFirst(split+1))
            guard foreground || (path == "/p/app/mc" && value == [8]) else{throw Issue("Open Control first.")}
            try require(allowed(path,value),"Unsupported device write.")
        default:throw Issue("Unknown packet.")
        }
        return Data(b)
    }
    static func allowed(_ path:String,_ value:[UInt8]) -> Bool {
        let bits:UInt32=value.count==4 ? value.enumerated().reduce(0) { result,pair in
            result | (UInt32(pair.element) << (pair.offset * 8))
        } : UInt32.max
        let f=Float(bitPattern:bits)
        switch path {
        case "/p/app/mc":return value==[7] || value==[8]
        case "/p/app/hcs":return value.count==1 && value[0]<4
        case "/u/app/ui/stlm","/p/app/ltrn/cmd":return value==[0] || value==[1]
        case "/p/app/thc/temp":return (204.5...310).contains(f)
        case "/p/app/timo":return (0...60).contains(f)
        case "/p/app/tmpo":return (0...20).contains(f)
        case "/p/app/ltrn/time":return (0...7200).contains(f)
        case "/p/app/ltrn/colr":
            return value.count==8 && value[3]==0 && [0,1,5,6,7,21].contains(value[4]) && value.suffix(3).allSatisfy{$0==0}
        default:
            guard profilePath(path) else{return false}
            if path.hasSuffix("/name"){
                guard let name=String(bytes:value,encoding:.utf8) else{return false}
                return value.count<=31 && !name.trimmingCharacters(in:.whitespaces).isEmpty && name.rangeOfCharacter(from:.controlCharacters)==nil
            }
            if path.hasSuffix("/time"){return (1...3600).contains(bits)||(1...3600).contains(f)}
            return (100...350).contains(f)
        }
    }
}

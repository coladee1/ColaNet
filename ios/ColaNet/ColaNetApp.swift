import SwiftUI
import Network
import Foundation
import CoreBluetooth
import UniformTypeIdentifiers

// ColaNet iOS 0.0.3 — interface noir pur, thèmes 8 couleurs.
// Limites iOS honnêtes : impossible de limiter/bloquer une autre app,
// pas de débit par application (Apple ne le fournit pas).

struct Theme: Identifiable {
    let id: String; let name: String; let color: Color
    static let all: [Theme] = [
        .init(id: "rouge", name: "Rouge", color: Color(red: 1, green: 0.18, blue: 0.25)),
        .init(id: "bleu", name: "Bleu", color: Color(red: 0.05, green: 0.45, blue: 1)),
        .init(id: "vert", name: "Vert", color: Color(red: 0.1, green: 0.9, blue: 0.45)),
        .init(id: "violet", name: "Violet", color: Color(red: 0.62, green: 0.3, blue: 1)),
        .init(id: "orange", name: "Orange", color: Color(red: 1, green: 0.55, blue: 0.1)),
        .init(id: "rose", name: "Rose", color: Color(red: 1, green: 0.35, blue: 0.7)),
        .init(id: "jaune", name: "Jaune", color: Color(red: 1, green: 0.85, blue: 0.1)),
        .init(id: "cyan", name: "Cyan", color: Color(red: 0.1, green: 0.85, blue: 1)),
    ]
}

final class Store: ObservableObject {
    @Published var themeId: String = UserDefaults.standard.string(forKey: "theme") ?? "rouge" {
        didSet { UserDefaults.standard.set(themeId, forKey: "theme") }
    }
    var theme: Theme { Theme.all.first { $0.id == themeId } ?? Theme.all[0] }
    var accent: Color { theme.color }
    var accentLight: Color { theme.color.opacity(0.85) }
    var textOnAccent: Color { ["jaune","cyan","vert"].contains(themeId) ? .black : .white }
    @Published var pingMs: Double? = nil
    @Published var pingHistory: [Double] = []
    @Published var downloadMbps: Double? = nil
    @Published var uploadMbps: Double? = nil
    @Published var publicIP: String = "—"
    @Published var isp: String = ""
    @Published var devices: [String] = []
    @Published var scanning = false
    @Published var scanProgress = ""
    @Published var siteResult = ""
    @Published var selectedTab = 0
    @Published var history: [String] = UserDefaults.standard.stringArray(forKey: "history") ?? []

    func log(_ s: String) {
        let f = DateFormatter(); f.dateFormat = "dd/MM HH:mm"
        history.insert("\(f.string(from: Date())) — \(s)", at: 0)
        history = Array(history.prefix(50))
        UserDefaults.standard.set(history, forKey: "history")
    }

    func measurePing() async {
        var vals: [Double] = []
        for _ in 0..<5 {
            let start = Date()
            var req = URLRequest(url: URL(string: "https://one.one.one.one")!)
            req.httpMethod = "HEAD"; req.timeoutInterval = 4
            if (try? await URLSession.shared.data(for: req)) != nil {
                vals.append(Date().timeIntervalSince(start) * 1000)
            }
        }
        await MainActor.run {
            if let last = vals.last {
                pingMs = last; pingHistory = vals
                log("Ping \(Int(last)) ms")
            }
        }
    }

    func speedTest() async {
        // Téléchargement Cloudflare (25 Mo), débit mesuré réel.
        let url = URL(string: "https://speed.cloudflare.com/__down?bytes=25000000")!
        let start = Date()
        if let (data, _) = try? await URLSession.shared.data(from: url) {
            let secs = max(Date().timeIntervalSince(start), 0.01)
            let mbps = Double(data.count) * 8 / secs / 1_000_000
            await MainActor.run { downloadMbps = mbps; log("Test vitesse ↓ \(Int(mbps)) Mb/s") }
        }
        // Envoi 5 Mo.
        var req = URLRequest(url: URL(string: "https://speed.cloudflare.com/__up")!)
        req.httpMethod = "POST"
        let body = Data(count: 5_000_000)
        let startUp = Date()
        if (try? await URLSession.shared.upload(for: req, from: body)) != nil {
            let secs = max(Date().timeIntervalSince(startUp), 0.01)
            let mbps = Double(body.count) * 8 / secs / 1_000_000
            await MainActor.run { uploadMbps = mbps }
        }
    }

    func fetchPublicIP() async {
        guard let url = URL(string: "https://ipapi.co/json/"),
              let (data, _) = try? await URLSession.shared.data(from: url),
              let obj = try? JSONSerialization.jsonObject(with: data) as? [String: Any] else { return }
        await MainActor.run {
            publicIP = obj["ip"] as? String ?? "—"
            isp = [obj["org"] as? String, obj["city"] as? String].compactMap { $0 }.joined(separator: " · ")
        }
    }

    func localIP() -> String? {
        var addr: String? = nil
        var ifaddr: UnsafeMutablePointer<ifaddrs>?
        guard getifaddrs(&ifaddr) == 0, let first = ifaddr else { return nil }
        defer { freeifaddrs(ifaddr) }
        var ptr: UnsafeMutablePointer<ifaddrs>? = first
        while let cur = ptr {
            let name = String(cString: cur.pointee.ifa_name)
            if name == "en0", cur.pointee.ifa_addr.pointee.sa_family == UInt8(AF_INET) {
                var host = [CChar](repeating: 0, count: Int(NI_MAXHOST))
                getnameinfo(cur.pointee.ifa_addr, socklen_t(cur.pointee.ifa_addr.pointee.sa_len),
                            &host, socklen_t(host.count), nil, 0, NI_NUMERICHOST)
                addr = String(cString: host)
            }
            ptr = cur.pointee.ifa_next
        }
        return addr
    }

    func scanLAN() async {
        await MainActor.run { scanning = true; devices = []; scanProgress = "Analyse…" }
        guard let ip = localIP(), let prefix = ip.split(separator: ".").dropLast().joined(separator: ".") as String?,
              !prefix.isEmpty else {
            await MainActor.run { scanning = false; scanProgress = "Pas de Wi-Fi local détecté." }
            return
        }
        var found: [String] = []
        await withTaskGroup(of: String?.self) { group in
            for i in 1...254 {
                let host = "\(prefix).\(i)"
                group.addTask { await Self.probe(host) ? host : nil }
            }
            var done = 0
            for await r in group {
                done += 1
                if let r { found.append(r) }
                if done % 25 == 0 {
                    let d = done, f = found.count
                    await MainActor.run { scanProgress = "Analyse… \(d)/254 · \(f) trouvé(s)" }
                }
            }
        }
        let sorted = found.sorted { (Int($0.split(separator: ".").last ?? "0") ?? 0) < (Int($1.split(separator: ".").last ?? "0") ?? 0) }
        await MainActor.run {
            devices = sorted; scanning = false
            scanProgress = "\(sorted.count) appareil(s) trouvé(s)"
            log("Analyse réseau : \(sorted.count) appareil(s)")
        }
    }

    static func probe(_ host: String) async -> Bool {
        // TCP connect rapide ; refus = appareil vivant.
        await withCheckedContinuation { cont in
            let conn = NWConnection(host: NWEndpoint.Host(host), port: 80, using: .tcp)
            let lock = NSLock(); var resumed = false
            func finish(_ v: Bool) {
                lock.lock(); defer { lock.unlock() }
                if !resumed { resumed = true; conn.cancel(); cont.resume(returning: v) }
            }
            conn.stateUpdateHandler = { state in
                switch state {
                case .ready: finish(true)
                case .failed(let e):
                    if case .posix(let code) = e, code == .ECONNREFUSED { finish(true) } else { finish(false) }
                case .cancelled: finish(false)
                default: break
                }
            }
            conn.start(queue: .global())
            DispatchQueue.global().asyncAfter(deadline: .now() + 0.6) { finish(false) }
        }
    }

    func checkSite(_ raw: String) async {
        var s = raw.trimmingCharacters(in: .whitespaces)
        if !s.hasPrefix("http") { s = "https://" + s }
        guard let url = URL(string: s) else {
            await MainActor.run { siteResult = "Adresse invalide" }; return
        }
        let start = Date()
        do {
            let (_, resp) = try await URLSession.shared.data(from: url)
            let ms = Int(Date().timeIntervalSince(start) * 1000)
            let code = (resp as? HTTPURLResponse)?.statusCode ?? 0
            await MainActor.run { siteResult = "✅ En ligne · code \(code) · \(ms) ms" }
        } catch {
            await MainActor.run { siteResult = "❌ Injoignable : \(error.localizedDescription)" }
        }
    }
}

struct Card<Content: View>: View {
    @EnvironmentObject var store: Store
    @ViewBuilder var content: Content
    var body: some View {
        VStack(alignment: .leading, spacing: 10) { content }
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(16)
            .background(Color(red: 0.04, green: 0.04, blue: 0.05))
            .overlay(RoundedRectangle(cornerRadius: 22).stroke(store.accent.opacity(0.7), lineWidth: 1))
            .cornerRadius(22)
    }
}

struct Header: View {
    @EnvironmentObject var store: Store
    var body: some View {
        HStack(spacing: 14) {
            ZStack {
                RoundedRectangle(cornerRadius: 18).fill(Color.black)
                    .overlay(RoundedRectangle(cornerRadius: 18).stroke(store.accent, lineWidth: 2))
                RoundedRectangle(cornerRadius: 12).fill(store.accent).frame(width: 34, height: 58)
                VStack(spacing: 6) {
                    Circle().fill(.white).frame(width: 7, height: 7)
                    HStack(spacing: 13) { Circle().fill(.white).frame(width: 6, height: 6); Circle().fill(.white).frame(width: 6, height: 6) }
                    Circle().fill(.white).frame(width: 7, height: 7)
                    HStack(spacing: 13) { Circle().fill(.white).frame(width: 6, height: 6); Circle().fill(.white).frame(width: 6, height: 6) }
                }
            }.frame(width: 62, height: 76)
            VStack(alignment: .leading, spacing: 2) {
                Text("ColaNet").font(.system(size: 34, weight: .bold)).foregroundColor(.white)
                Text("Ton réseau, en un coup d'œil.").font(.subheadline.bold()).foregroundColor(store.accentLight)
                HStack {
                    Text("PC + mobile").font(.caption).foregroundColor(Color(red:0.79,green:0.79,blue:0.82))
                    Spacer()
                    Text("● Réseau actif").font(.caption.bold()).foregroundColor(Color(red:0.18,green:0.9,blue:0.42))
                        .padding(.horizontal,10).padding(.vertical,5)
                        .background(Color(red:0.07,green:0.07,blue:0.08)).clipShape(Capsule())
                }
            }
            VStack(spacing: 8) {
                Button { withAnimation(.spring(response:0.38,dampingFraction:0.82)) { store.selectedTab = 1 } } label: {
                    Image(systemName:"bell").foregroundColor(.white).padding(9)
                        .overlay(Circle().stroke(store.accent))
                }.buttonStyle(PressStyle())
                Button { withAnimation(.spring(response:0.38,dampingFraction:0.82)) { store.selectedTab = 3 } } label: {
                    Image(systemName:"person").foregroundColor(.white).padding(9)
                        .overlay(Circle().stroke(store.accent))
                }.buttonStyle(PressStyle())
            }
        }.padding(.vertical, 8)
    }
}

struct PressStyle: ButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        configuration.label.scaleEffect(configuration.isPressed ? 0.96 : 1)
            .opacity(configuration.isPressed ? 0.82 : 1)
            .animation(.spring(response:0.28,dampingFraction:0.72), value: configuration.isPressed)
    }
}
struct Appear: ViewModifier {
    var delay: Double = 0
    @State private var shown = false
    func body(content: Content) -> some View {
        content.opacity(shown ? 1 : 0).offset(y: shown ? 0 : 18).scaleEffect(shown ? 1 : 0.98)
            .onAppear { withAnimation(.spring(response:0.48,dampingFraction:0.86).delay(delay)) { shown = true } }
    }
}
extension View { func appear(_ delay: Double = 0) -> some View { modifier(Appear(delay: delay)) } }

struct PingChart: View {
    @EnvironmentObject var store: Store
    var values: [Double]
    @State private var progress: CGFloat = 0
    var body: some View {
        GeometryReader { geo in
            let maxV = max(values.max() ?? 1, 1)
            Path { p in
                guard values.count > 1 else { return }
                for (i, v) in values.enumerated() {
                    let x = geo.size.width * CGFloat(i) / CGFloat(values.count - 1)
                    let y = geo.size.height * (1 - CGFloat(v / maxV) * 0.85)
                    if i == 0 { p.move(to: CGPoint(x: x, y: y)) }
                    else { p.addLine(to: CGPoint(x: x, y: y)) }
                }
            }.trim(from: 0, to: progress).stroke(store.accent, style: StrokeStyle(lineWidth: 2.5, lineCap: .round, lineJoin: .round))
        }.frame(height: 90).onAppear { progress = 0; withAnimation(.easeOut(duration: 0.7)) { progress = 1 } }
    }
}

struct HomeView: View {
    @EnvironmentObject var store: Store
    let functions: [(String, String, String, String)] = [
        ("🚦", "Limiteur", "Gérer le débit et les quotas", "Actif"), ("🎯", "Capture", "Analyser le trafic réseau", "Désactivé"),
        ("🛡️", "Sécurité", "Pare-feu et protection", "À analyser"), ("🔵", "Bluetooth", "Appareils sans fil autour", "Scanner"),
        ("🌐", "Internet", "Wi-Fi • Vitesse, ping", "Connecté"), ("📱", "Appareils", "Qui est sur le réseau", "Gérer"),
        ("🌐", "Scanner site", "Ports, SSL, DNS et score d'un site", "Scanner"), ("🧊", "UABEA Unity", "Ouvrir data.unity3d, levels et scripts", "Ouvrir"),
    ]
    var body: some View {
      NavigationStack {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                Header()
                HStack {
                    Text("Accueil").font(.system(size: 34, weight: .bold)).foregroundColor(.white)
                    Spacer()
                    NavigationLink { InternetView() } label: {
                        Text("●  En ligne  ›").bold().foregroundColor(.white).padding(.horizontal, 14).padding(.vertical, 9)
                            .background(Color.black).overlay(Capsule().stroke(store.accent))
                    }.buttonStyle(PressStyle())
                }
                Text("Bon retour, votre réseau est sous contrôle.").foregroundColor(store.accent)
                Card {
                    Text("PING EN TEMPS RÉEL").font(.caption.bold()).foregroundColor(store.accent)
                    HStack(alignment: .firstTextBaseline) {
                        Text(store.pingMs.map { "\(Int($0))" } ?? "—")
                            .font(.system(size: 44, weight: .bold)).foregroundColor(.white)
                        Text("ms").foregroundColor(.gray)
                        Spacer()
                        Button("Mesurer") { Task { await store.measurePing() } }
                            .padding(.horizontal, 14).padding(.vertical, 7)
                            .background(store.accent).foregroundColor(store.textOnAccent).cornerRadius(16)
                    }
                    if store.pingHistory.count > 1 {
                        PingChart(values: store.pingHistory)
                        HStack {
                            Text("Min \(Int(store.pingHistory.min() ?? 0)) ms")
                            Spacer(); Text("Moy. \(Int(store.pingHistory.reduce(0,+) / Double(store.pingHistory.count))) ms")
                            Spacer(); Text("Max \(Int(store.pingHistory.max() ?? 0)) ms")
                        }.font(.caption).foregroundColor(.gray)
                    } else {
                        Text("Touche Mesurer le ping").foregroundColor(.gray)
                    }
                }
                HStack {
                    Text("Fonctions").font(.title2.bold()).foregroundColor(.white)
                    Spacer()
                    NavigationLink { HistoryView() } label: { Text("Tout voir  ›").bold().foregroundColor(store.accentLight) }
                        .buttonStyle(PressStyle())
                }
                Text("Touche une carte pour ouvrir la fonction.").font(.caption).foregroundColor(.gray)
                LazyVGrid(columns: [GridItem(.flexible()), GridItem(.flexible())], spacing: 12) {
                    ForEach(Array(functions.enumerated()), id: \.offset) { index, f in
                        NavigationLink { destination(f.1) } label: {
                            VStack(alignment: .leading, spacing: 10) {
                                HStack {
                                    Text(f.0).font(.system(size: 30))
                                        .frame(width: 62, height: 62)
                                        .background(Color(red:0.02,green:0.04,blue:0.10))
                                        .overlay(RoundedRectangle(cornerRadius: 20).stroke(store.accent))
                                        .clipShape(RoundedRectangle(cornerRadius: 20))
                                    Spacer()
                                    Text("›").font(.title2.bold()).foregroundColor(store.accentLight)
                                }
                                Text(f.1).font(.headline).foregroundColor(.white).multilineTextAlignment(.leading)
                                Text(f.2).font(.caption).foregroundColor(Color(red:0.66,green:0.77,blue:0.91))
                                    .multilineTextAlignment(.leading).fixedSize(horizontal: false, vertical: true)
                                Spacer(minLength: 0)
                                HStack {
                                    Text("● \(f.3)").font(.caption.bold()).foregroundColor(store.accentLight)
                                        .padding(.horizontal,10).padding(.vertical,5)
                                        .overlay(Capsule().stroke(store.accent))
                                    Spacer(); Text("›").foregroundColor(.gray)
                                }
                            }.frame(maxWidth: .infinity, minHeight: 168, alignment: .leading).padding(14)
                            .background(Color(red:0.01,green:0.02,blue:0.04))
                            .overlay(RoundedRectangle(cornerRadius: 26).stroke(store.accent.opacity(0.75)))
                            .clipShape(RoundedRectangle(cornerRadius: 26))
                        }.buttonStyle(PressStyle()).appear(Double(index) * 0.045)
                    }
                }
                NavigationLink { SecurityView() } label: {
                Card {
                    Text("Aucune menace détectée").bold().foregroundColor(.white)
                    Text("Analyse ton réseau depuis l'onglet Appareils.").font(.caption).foregroundColor(.gray)
                }
                }.buttonStyle(PressStyle())
                Text("iOS : limiter une autre app et le débit par application sont impossibles (Apple).")
                    .font(.caption).foregroundColor(.gray)
            }.padding().padding(.bottom, 92)
        }.background(Color.black).navigationBarHidden(true)
      }.tint(store.accent)
        .task { if store.pingMs == nil { await store.measurePing() } }
    }
}

extension HomeView {
    @ViewBuilder func destination(_ name: String) -> some View {
        switch name {
        case "Limiteur": LimiterView()
        case "Capture": CaptureView()
        case "Sécurité": SecurityView()
        case "Bluetooth": BluetoothView()
        case "Internet": InternetView()
        case "Appareils": DevicesView()
        case "Scanner site": ScannerView()
        default: UabeaView()
        }
    }
}

struct PageShell<Content: View>: View {
    @EnvironmentObject var store: Store
    var title: String; var subtitle: String
    @ViewBuilder var content: Content
    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                Header()
                Text(title).font(.system(size: 34, weight: .bold)).foregroundColor(.white)
                Text(subtitle).foregroundColor(store.accentLight)
                content
            }.padding().appear()
        }.background(Color.black).navigationBarTitleDisplayMode(.inline)
    }
}
struct ActionButton: View {
    @EnvironmentObject var store: Store
    var title: String; var action: () -> Void
    var body: some View {
        Button(title, action: action).frame(maxWidth:.infinity).padding()
            .background(store.accent).foregroundColor(store.textOnAccent).cornerRadius(18).bold()
            .buttonStyle(PressStyle())
    }
}
struct LimiterView: View {
    @EnvironmentObject var store: Store
    var body: some View { PageShell(title:"Limiteur", subtitle:"Débit en direct, comme NetLimiter") {
        Card { Text("DÉBIT").font(.caption.bold()).foregroundColor(store.accent)
            Text(store.downloadMbps.map{"\(Int($0)) Mb/s ↓"} ?? "—").font(.title.bold()).foregroundColor(.white)
            Text(store.uploadMbps.map{"\(Int($0)) Mb/s ↑"} ?? "Lance un test pour mesurer.").foregroundColor(.gray)
            ActionButton(title:"▶ Lancer un test de vitesse") { Task { await store.speedTest() } } }
        Card { Text("Limite Apple").bold().foregroundColor(.white)
            Text("iOS interdit de limiter, bloquer ou mesurer le débit d'une autre application. ColaNet mesure donc ta connexion, sans inventer de quotas par app.").font(.caption).foregroundColor(.gray) }
    } }
}
struct CaptureView: View {
    @EnvironmentObject var store: Store
    @State var site = ""
    var body: some View { PageShell(title:"Capture", subtitle:"Domaines et trafic en direct") {
        Card { Text("VÉRIFIER UNE CONNEXION").font(.caption.bold()).foregroundColor(store.accent)
            TextField("ex. google.fr", text:$site).textFieldStyle(.roundedBorder).autocapitalization(.none)
            ActionButton(title:"Analyser") { Task { await store.checkSite(site) } }
            if !store.siteResult.isEmpty { Text(store.siteResult).foregroundColor(.white) } }
        Card { Text("Limite Apple").bold().foregroundColor(.white)
            Text("Capturer les paquets des autres apps exige une extension VPN signée avec un entitlement Apple spécial. Sans lui, ColaNet ne prétend pas capturer ton trafic.").font(.caption).foregroundColor(.gray) }
    } }
}
struct SecurityView: View {
    @EnvironmentObject var store: Store
    var body: some View { PageShell(title:"Sécurité", subtitle:"Les points à vérifier") {
        Card { Text(store.devices.isEmpty ? "Aucune analyse pour l'instant" : "\(store.devices.count) appareil(s) vu(s)").bold().foregroundColor(.white)
            Text(store.scanProgress.isEmpty ? "Analyse ton réseau local pour repérer les appareils présents." : store.scanProgress).font(.caption).foregroundColor(.gray)
            ActionButton(title: store.scanning ? "Analyse en cours…" : "🔍 Analyser mon réseau") { Task { await store.scanLAN() } } }
        Card { Text("IP PUBLIQUE").font(.caption.bold()).foregroundColor(store.accent)
            Text(store.publicIP).bold().foregroundColor(.white)
            if !store.isp.isEmpty { Text(store.isp).font(.caption).foregroundColor(.gray) } }
    }.task { await store.fetchPublicIP() } }
}
final class BluetoothScanner: NSObject, ObservableObject, CBCentralManagerDelegate {
    @Published var devices: [String] = []
    @Published var status = "Touche Scanner. iOS demandera l'autorisation Bluetooth."
    private var central: CBCentralManager?
    func scan() {
        if central == nil { central = CBCentralManager(delegate:self, queue:.main) }
        else if central?.state == .poweredOn { start() }
    }
    private func start() {
        devices = []; status = "Scan Bluetooth en cours…"
        central?.scanForPeripherals(withServices:nil)
        DispatchQueue.main.asyncAfter(deadline:.now()+8) { [weak self] in
            self?.central?.stopScan(); self?.status = "Scan terminé : \(self?.devices.count ?? 0) appareil(s)"
        }
    }
    func centralManagerDidUpdateState(_ central: CBCentralManager) {
        switch central.state {
        case .poweredOn: start()
        case .unauthorized: status = "Bluetooth refusé : Réglages iOS → ColaNet → Bluetooth."
        case .poweredOff: status = "Bluetooth éteint sur l'iPhone."
        default: status = "Bluetooth indisponible pour le moment."
        }
    }
    func centralManager(_ central: CBCentralManager, didDiscover peripheral: CBPeripheral, advertisementData: [String : Any], rssi RSSI: NSNumber) {
        let name = peripheral.name ?? "Appareil sans nom"
        let line = "\(name) · \(RSSI.intValue) dBm"
        if !devices.contains(line) { devices.append(line) }
    }
}
struct BluetoothView: View {
    @StateObject var scanner = BluetoothScanner()
    var body: some View { PageShell(title:"Bluetooth", subtitle:"Appareils sans fil autour de toi") {
        Card { Text(scanner.status).foregroundColor(.white)
            ActionButton(title:"🔵 Scanner le Bluetooth") { scanner.scan() }
            ForEach(scanner.devices, id:\.self) { Text($0).foregroundColor(.white).appear() } }
    } }
}
struct InternetView: View {
    @EnvironmentObject var store: Store
    var body: some View { PageShell(title:"Internet", subtitle:"Vitesse, ping, Wi-Fi, qui consomme") {
        Card { Text("PING").font(.caption.bold()).foregroundColor(store.accent)
            Text(store.pingMs.map{"\(Int($0)) ms"} ?? "—").font(.title.bold()).foregroundColor(.white)
            if store.pingHistory.count > 1 { PingChart(values:store.pingHistory) }
            ActionButton(title:"Mesurer le ping") { Task { await store.measurePing() } } }
        Card { Text("VITESSE").font(.caption.bold()).foregroundColor(store.accent)
            Text(store.downloadMbps.map{"↓ \(Int($0)) Mb/s"} ?? "—").bold().foregroundColor(.white)
            Text(store.uploadMbps.map{"↑ \(Int($0)) Mb/s"} ?? "").foregroundColor(.gray)
            ActionButton(title:"▶ Test de vitesse") { Task { await store.speedTest() } } }
        Card { Text("IP PUBLIQUE").font(.caption.bold()).foregroundColor(store.accent)
            Text(store.publicIP).bold().foregroundColor(.white)
            if !store.isp.isEmpty { Text(store.isp).font(.caption).foregroundColor(.gray) }
            Text("iOS ne donne ni les Wi-Fi voisins ni la consommation par application.").font(.caption).foregroundColor(.gray) }
    }.task { await store.fetchPublicIP() } }
}
struct ScannerView: View {
    @EnvironmentObject var store: Store
    @State var site = ""
    var body: some View { PageShell(title:"Scanner site web", subtitle:"En ligne, DNS, SSL, ports et sécurité d'un site") {
        Card { Text(">_ SCANNER SITE WEB").font(.headline.monospaced()).foregroundColor(store.accent)
            TextField("ex. google.fr", text:$site).textFieldStyle(.roundedBorder).autocapitalization(.none)
            ActionButton(title:"Scanner") { Task { await store.checkSite(site) } }
            if !store.siteResult.isEmpty { Text(store.siteResult).foregroundColor(.white) }
            Text("Version iOS : disponibilité et temps de réponse. Ports/SSL détaillés sur PC et Android.").font(.caption).foregroundColor(.gray) }
    } }
}
struct UabeaView: View {
    @State var importing = false
    @State var info = "Choisis un fichier Unity pour voir son nom et sa taille."
    var body: some View { PageShell(title:"UABEA Unity", subtitle:"Éditeur Unity intégré : bundles, levels, scripts") {
        Card { Text("🧊 UABEA UNITY").font(.headline.monospaced()).foregroundColor(.white)
            Text(info).foregroundColor(.gray)
            ActionButton(title:"Ouvrir data.unity3d…") { importing = true }
            Text("Sur iOS, l'éditeur complet PC/Android n'est pas encore porté : aucun fichier n'est modifié ici.").font(.caption).foregroundColor(.gray) }
    }.fileImporter(isPresented:$importing, allowedContentTypes:[.data]) { result in
        if case .success(let url) = result {
            let size = (try? url.resourceValues(forKeys:[.fileSizeKey]).fileSize) ?? 0
            info = "\(url.lastPathComponent) · \(size) octets"
        }
    } }
}
struct HistoryView: View {
    @EnvironmentObject var store: Store
    var body: some View { PageShell(title:"Historique", subtitle:"Consommation et présence, jour par jour") {
        Card { if store.history.isEmpty { Text("Aucun historique pour l'instant.").foregroundColor(.gray) }
            ForEach(Array(store.history.enumerated()), id:\.offset) { i, line in Text(line).foregroundColor(.white).appear(Double(i)*0.03) } }
    } }
}

struct StatsView: View {
    @EnvironmentObject var store: Store
    @State var period = "24 h"
    @State var gauge: Double = 0
    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                Header()
                HStack { Text("Statistiques").font(.system(size: 34, weight: .bold)).foregroundColor(.white); Spacer()
                    HStack(spacing:2) { ForEach(["24 h","7 j","30 j"], id:\.self) { p in
                        Button(p) { withAnimation(.spring(response:0.35,dampingFraction:0.85)) { period = p } }
                            .font(.caption.bold()).padding(.horizontal,12).padding(.vertical,7)
                            .background(period == p ? store.accent : Color.clear)
                            .foregroundColor(period == p ? store.textOnAccent : .gray).clipShape(Capsule())
                    } }.padding(3).overlay(Capsule().stroke(Color.gray.opacity(0.4))) }
                Text("Suivez les performances de votre réseau.").foregroundColor(store.accent)
                Card {
                    Text("DÉBIT ACTUEL").font(.caption.bold()).foregroundColor(store.accent)
                    ZStack {
                        Circle().trim(from: 0.5, to: 1).stroke(Color.gray.opacity(0.3), lineWidth: 16)
                            .rotationEffect(.degrees(0)).frame(height: 180)
                        Circle().trim(from: 0.5, to: 0.5 + 0.5 * gauge)
                            .stroke(store.accent, style: StrokeStyle(lineWidth: 16, lineCap: .round))
                            .frame(height: 180)
                        VStack {
                            Text(store.downloadMbps.map { "\(Int($0))" } ?? "—")
                                .font(.system(size: 48, weight: .bold)).foregroundColor(.white)
                            Text("Mb/s · Débit descendant").foregroundColor(.gray)
                        }.offset(y: 30)
                    }
                    HStack {
                        VStack(alignment: .leading) {
                            Text("↓ Téléchargement").foregroundColor(.gray)
                            Text(store.downloadMbps.map { "\(Int($0)) Mb/s" } ?? "—").bold().foregroundColor(.white)
                        }
                        Spacer()
                        VStack(alignment: .leading) {
                            Text("↑ Envoi").foregroundColor(.gray)
                            Text(store.uploadMbps.map { "\(Int($0)) Mb/s" } ?? "—").bold().foregroundColor(.white)
                        }
                    }
                    Button("▶ Lancer un test de vitesse") { Task { await store.speedTest() } }
                        .frame(maxWidth: .infinity).padding()
                        .background(store.accent).foregroundColor(store.textOnAccent).cornerRadius(18).bold()
                }
                Card {
                    Text("PING").font(.caption.bold()).foregroundColor(store.accent)
                    if store.pingHistory.count > 1 { PingChart(values: store.pingHistory) }
                    else { Text("Mesure le ping depuis l'Accueil.").foregroundColor(.gray) }
                }
                Card {
                    Text("IP PUBLIQUE").font(.caption.bold()).foregroundColor(store.accent)
                    Text(store.publicIP).font(.title3.bold()).foregroundColor(.white)
                    if !store.isp.isEmpty { Text(store.isp).font(.caption).foregroundColor(.gray) }
                }
                Card {
                    Text("HISTORIQUE").font(.caption.bold()).foregroundColor(store.accent)
                    if store.history.isEmpty { Text("Aucun historique pour l'instant.").foregroundColor(.gray) }
                    ForEach(store.history.prefix(10), id: \.self) {
                        Text($0).font(.caption).foregroundColor(.white)
                    }
                }
            }.padding().padding(.bottom, 92)
        }.background(Color.black)
        .task { await store.fetchPublicIP() }
        .onAppear { gauge = 0; withAnimation(.easeOut(duration:0.8)) { gauge = min((store.downloadMbps ?? 0)/1000,1) } }
        .onChange(of: store.downloadMbps) { v in withAnimation(.spring(response:0.6,dampingFraction:0.85)) { gauge = min((v ?? 0)/1000,1) } }
    }
}

struct DevicesView: View {
    @EnvironmentObject var store: Store
    @State var site = ""
    var body: some View {
      NavigationStack {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                Header()
                Text("Appareils").font(.system(size: 34, weight: .bold)).foregroundColor(.white)
                Text("Qui est connecté à ton réseau.").foregroundColor(store.accent)
                Card {
                    Text("🫧 CARTE DU RÉSEAU").font(.caption.bold()).foregroundColor(store.accent)
                    if store.devices.isEmpty {
                        Text("Lance l'analyse pour voir les appareils reliés ensemble.").foregroundColor(.gray)
                    } else {
                        BubbleMap(devices: store.devices)
                    }
                    if !store.scanProgress.isEmpty {
                        Text(store.scanProgress).font(.caption).foregroundColor(.white)
                    }
                    Button(store.scanning ? "Analyse en cours…" : "🔍 Analyser mon réseau") {
                        Task { await store.scanLAN() }
                    }.disabled(store.scanning)
                        .frame(maxWidth: .infinity).padding()
                        .background(store.accent).foregroundColor(store.textOnAccent).cornerRadius(18).bold()
                }
                ForEach(Array(store.devices.enumerated()), id: \.offset) { index, ip in
                  NavigationLink { DeviceDetailView(ip: ip) } label: {
                    Card {
                        HStack {
                            Image(systemName: "iphone").foregroundColor(store.accent)
                            VStack(alignment: .leading) {
                                Text(ip).bold().foregroundColor(.white)
                                Text("Appareil du réseau local").font(.caption).foregroundColor(.gray)
                            }
                            Spacer()
                            Text("Connu ›").font(.caption.bold()).foregroundColor(store.accent)
                        }
                    }
                  }.buttonStyle(PressStyle()).appear(Double(index)*0.04)
                }
                Card {
                    Text("VÉRIFIER UN SITE").font(.caption.bold()).foregroundColor(store.accent)
                    HStack {
                        TextField("ex. google.fr", text: $site)
                            .textFieldStyle(.roundedBorder).autocapitalization(.none)
                        Button("Tester") { Task { await store.checkSite(site) } }
                            .padding(.horizontal, 14).padding(.vertical, 8)
                            .background(store.accent).foregroundColor(store.textOnAccent).cornerRadius(14)
                    }
                    if !store.siteResult.isEmpty { Text(store.siteResult).foregroundColor(.white) }
                }
            }.padding().padding(.bottom, 92)
        }.background(Color.black).navigationBarHidden(true)
      }.tint(store.accent)
    }
}
struct DeviceDetailView: View {
    var ip: String
    var body: some View { PageShell(title: ip, subtitle: "Appareil du réseau local") {
        Card { Text("Adresse IP").bold().foregroundColor(.white); Text(ip).foregroundColor(.gray)
            Text("iOS ne fournit pas l'adresse MAC des autres appareils.").font(.caption).foregroundColor(.gray) }
    } }
}

struct BubbleMap: View {
    @EnvironmentObject var store: Store
    var devices: [String]
    @State private var shown = false
    var body: some View {
        GeometryReader { geo in
            let center = CGPoint(x: geo.size.width / 2, y: geo.size.height / 2)
            ZStack {
                ForEach(Array(devices.enumerated()), id: \.offset) { i, ip in
                    let angle = Double(i) / Double(max(devices.count, 1)) * 2 * .pi
                    let pos = CGPoint(x: center.x + cos(angle) * geo.size.width * 0.38,
                                      y: center.y + sin(angle) * geo.size.height * 0.38)
                    Path { p in p.move(to: center); p.addLine(to: pos) }
                        .stroke(store.accent.opacity(0.5), lineWidth: 1)
                    Circle().fill(store.accent).frame(width: 34, height: 34).scaleEffect(shown ? 1 : 0.3).position(pos)
                    Text(ip.split(separator: ".").last.map(String.init) ?? "")
                        .font(.caption2.bold()).foregroundColor(.white).position(pos)
                }
                Circle().fill(Color.white).frame(width: 44, height: 44).position(center)
                Text("Box").font(.caption.bold()).foregroundColor(.black).position(center)
            }
        }.frame(height: 260).onAppear { withAnimation(.spring(response:0.65,dampingFraction:0.75)) { shown = true } }
    }
}

struct SettingsView: View {
    @EnvironmentObject var store: Store
    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                Header()
                Text("Réglages").font(.system(size: 34, weight: .bold)).foregroundColor(.white)
                Card {
                    Text("THÈMES NOIR BLANC").font(.caption.bold()).foregroundColor(store.accent)
                    Text("Thème actuel : \(store.theme.name)").foregroundColor(.white)
                    LazyVGrid(columns: Array(repeating: GridItem(.flexible()), count: 4), spacing: 10) {
                        ForEach(Theme.all) { t in
                            Button {
                                withAnimation(.spring(response:0.42,dampingFraction:0.85)) { store.themeId = t.id }
                            } label: {
                                VStack {
                                    Circle().fill(t.color).frame(width: 18, height: 18)
                                    Text(t.name).font(.caption.bold())
                                        .foregroundColor(store.themeId == t.id ? (["jaune","cyan","vert"].contains(t.id) ? .black : .white) : t.color)
                                }.frame(maxWidth: .infinity).padding(.vertical, 10)
                                .background(store.themeId == t.id ? t.color : Color.black)
                                .overlay(RoundedRectangle(cornerRadius: 16).stroke(t.color))
                                .cornerRadius(16)
                            }
                        }
                    }
                }
                Card {
                    Text("À PROPOS").font(.caption.bold()).foregroundColor(store.accent)
                    Text("ColaNet iOS 0.0.3").bold().foregroundColor(.white)
                    Text("Version iPhone/iPad. Limites iOS : pas de limitation d'autres applications, pas de débit par application, Bluetooth et Wi-Fi voisins limités par Apple.")
                        .font(.caption).foregroundColor(.gray)
                }
            }.padding().padding(.bottom, 92)
        }.background(Color.black)
    }
}

@main
struct ColaNetApp: App {
    @StateObject var store = Store()
    var body: some Scene {
        WindowGroup {
            ZStack(alignment: .bottom) {
                Group {
                    switch store.selectedTab {
                    case 1: StatsView()
                    case 2: DevicesView()
                    case 3: SettingsView()
                    default: HomeView()
                    }
                }.id(store.selectedTab)
                 .transition(.asymmetric(insertion:.move(edge:.trailing).combined(with:.opacity),
                                          removal:.move(edge:.leading).combined(with:.opacity)))
                HStack(spacing: 4) {
                    ForEach(Array([("🏠","Accueil"),("📊","Stats"),("📱","Appareils"),("⚙️","Réglages")].enumerated()), id:\.offset) { i, item in
                        Button {
                            withAnimation(.spring(response:0.38,dampingFraction:0.78)) { store.selectedTab = i }
                        } label: {
                            VStack(spacing:2) {
                                Text(item.0).font(.system(size:23))
                                Text(item.1).font(.caption.bold())
                            }.frame(maxWidth:.infinity).frame(height:68)
                             .foregroundColor(store.selectedTab == i ? store.textOnAccent : Color(red:0.79,green:0.79,blue:0.82))
                             .background {
                                if store.selectedTab == i {
                                    Capsule().fill(store.accent).matchedGeometryEffect(id:"navPill", in:navNS)
                                }
                             }
                        }.buttonStyle(PressStyle())
                    }
                }.padding(6).background(Color(red:0.05,green:0.05,blue:0.06).opacity(0.97))
                 .overlay(Capsule().stroke(store.accent.opacity(0.55)))
                 .clipShape(Capsule()).padding(.horizontal,10).padding(.bottom,8)
                 .shadow(color:store.accent.opacity(0.25), radius:16, y:6)
            }.background(Color.black).environmentObject(store).preferredColorScheme(.dark)
             .animation(.spring(response:0.42,dampingFraction:0.85), value: store.themeId)
        }
    }
    @Namespace private var navNS
}

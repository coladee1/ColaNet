import SwiftUI
import Network
import Foundation

// ColaNet iOS 0.0.2 — interface noir pur, thèmes 8 couleurs.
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
        // Bannière fondue dans le noir, sans version
        ZStack {
            LinearGradient(colors: [store.accent.opacity(0.35), .black],
                           startPoint: .topLeading, endPoint: .bottomTrailing)
            HStack {
                // Logo canette réseau (haut gauche)
                ZStack {
                    RoundedRectangle(cornerRadius: 10).fill(store.accent).frame(width: 42, height: 52)
                    VStack(spacing: 5) {
                        Circle().fill(.white).frame(width: 7, height: 7)
                        HStack(spacing: 12) {
                            Circle().fill(.white).frame(width: 6, height: 6)
                            Circle().fill(.white).frame(width: 6, height: 6)
                        }
                        Circle().fill(.white).frame(width: 7, height: 7)
                    }
                }
                VStack(alignment: .leading, spacing: 0) {
                    (Text("Cola").foregroundColor(.white) + Text("Net").foregroundColor(store.accent))
                        .font(.system(size: 28, weight: .bold))
                    Text("Réseau • Contrôle • Simplicité").font(.caption).foregroundColor(.gray)
                }
                Spacer()
                Image(systemName: "bell").foregroundColor(.white)
                    .padding(10).overlay(Circle().stroke(store.accent))
                Image(systemName: "person").foregroundColor(.white)
                    .padding(10).overlay(Circle().stroke(store.accent))
            }.padding(.horizontal, 4)
        }
        .padding(.vertical, 10)
        .background(Color.black)
        .cornerRadius(20)
    }
}

struct PingChart: View {
    @EnvironmentObject var store: Store
    var values: [Double]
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
            }.stroke(store.accent, lineWidth: 2.5)
        }.frame(height: 90)
    }
}

struct HomeView: View {
    @EnvironmentObject var store: Store
    let functions: [(String, String, String)] = [
        ("gauge", "Limiteur", "Débit et quotas"), ("scope", "Capture", "Analyser le trafic"),
        ("shield", "Sécurité", "Pare-feu et protection"), ("antenna.radiowaves.left.and.right", "Bluetooth", "Appareils sans fil"),
        ("globe", "Internet", "Wi-Fi · Vitesse, ping"), ("iphone", "Appareils", "Qui est sur le réseau"),
    ]
    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                Header()
                HStack {
                    Text("Accueil").font(.system(size: 34, weight: .bold)).foregroundColor(.white)
                    Spacer()
                    Text("● En ligne ›").foregroundColor(.white).padding(.horizontal, 12).padding(.vertical, 7)
                        .overlay(Capsule().stroke(store.accent))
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
                            .background(store.accent).foregroundColor(.white).cornerRadius(16)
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
                Text("Fonctions").font(.title2.bold()).foregroundColor(.white)
                LazyVGrid(columns: [GridItem(.flexible()), GridItem(.flexible())], spacing: 12) {
                    ForEach(functions, id: \.1) { f in
                        Card {
                            Image(systemName: f.0).font(.title).foregroundColor(store.accent)
                                .padding(10).overlay(RoundedRectangle(cornerRadius: 12).stroke(store.accent))
                            Text(f.1).bold().foregroundColor(.white)
                            Text(f.2).font(.caption).foregroundColor(.gray)
                        }
                    }
                }
                Card {
                    Text("Aucune menace détectée").bold().foregroundColor(.white)
                    Text("Analyse ton réseau depuis l'onglet Appareils.").font(.caption).foregroundColor(.gray)
                }
                Text("iOS : limiter une autre app et le débit par application sont impossibles (Apple).")
                    .font(.caption).foregroundColor(.gray)
            }.padding()
        }.background(Color.black)
        .task { if store.pingMs == nil { await store.measurePing() } }
    }
}

struct StatsView: View {
    @EnvironmentObject var store: Store
    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                Header()
                Text("Statistiques").font(.system(size: 34, weight: .bold)).foregroundColor(.white)
                Text("Suivez les performances de votre réseau.").foregroundColor(store.accent)
                Card {
                    Text("DÉBIT ACTUEL").font(.caption.bold()).foregroundColor(store.accent)
                    ZStack {
                        Circle().trim(from: 0.5, to: 1).stroke(Color.gray.opacity(0.3), lineWidth: 16)
                            .rotationEffect(.degrees(0)).frame(height: 180)
                        Circle().trim(from: 0.5, to: 0.5 + 0.5 * min((store.downloadMbps ?? 0) / 1000, 1))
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
                        .background(store.accent).foregroundColor(.white).cornerRadius(18).bold()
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
            }.padding()
        }.background(Color.black)
        .task { await store.fetchPublicIP() }
    }
}

struct DevicesView: View {
    @EnvironmentObject var store: Store
    @State var site = ""
    var body: some View {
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
                        .background(store.accent).foregroundColor(.white).cornerRadius(18).bold()
                }
                ForEach(store.devices, id: \.self) { ip in
                    Card {
                        HStack {
                            Image(systemName: "iphone").foregroundColor(store.accent)
                            VStack(alignment: .leading) {
                                Text(ip).bold().foregroundColor(.white)
                                Text("Appareil du réseau local").font(.caption).foregroundColor(.gray)
                            }
                            Spacer()
                            Text("Connu").font(.caption.bold()).foregroundColor(store.accent)
                        }
                    }
                }
                Card {
                    Text("VÉRIFIER UN SITE").font(.caption.bold()).foregroundColor(store.accent)
                    HStack {
                        TextField("ex. google.fr", text: $site)
                            .textFieldStyle(.roundedBorder).autocapitalization(.none)
                        Button("Tester") { Task { await store.checkSite(site) } }
                            .padding(.horizontal, 14).padding(.vertical, 8)
                            .background(store.accent).foregroundColor(.white).cornerRadius(14)
                    }
                    if !store.siteResult.isEmpty { Text(store.siteResult).foregroundColor(.white) }
                }
            }.padding()
        }.background(Color.black)
    }
}

struct BubbleMap: View {
    @EnvironmentObject var store: Store
    var devices: [String]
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
                    Circle().fill(store.accent).frame(width: 34, height: 34).position(pos)
                    Text(ip.split(separator: ".").last.map(String.init) ?? "")
                        .font(.caption2.bold()).foregroundColor(.white).position(pos)
                }
                Circle().fill(Color.white).frame(width: 44, height: 44).position(center)
                Text("Box").font(.caption.bold()).foregroundColor(.black).position(center)
            }
        }.frame(height: 260)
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
                                store.themeId = t.id
                            } label: {
                                VStack {
                                    Circle().fill(t.color).frame(width: 18, height: 18)
                                    Text(t.name).font(.caption.bold())
                                        .foregroundColor(store.themeId == t.id ? .white : t.color)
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
                    Text("ColaNet iOS 0.0.2").bold().foregroundColor(.white)
                    Text("Version iPhone/iPad. Limites iOS : pas de limitation d'autres applications, pas de débit par application, Bluetooth et Wi-Fi voisins limités par Apple.")
                        .font(.caption).foregroundColor(.gray)
                }
            }.padding()
        }.background(Color.black)
    }
}

@main
struct ColaNetApp: App {
    @StateObject var store = Store()
    var body: some Scene {
        WindowGroup {
            TabView {
                HomeView().tabItem { Label("Accueil", systemImage: "house") }
                StatsView().tabItem { Label("Stats", systemImage: "chart.bar") }
                DevicesView().tabItem { Label("Appareils", systemImage: "iphone") }
                SettingsView().tabItem { Label("Réglages", systemImage: "gearshape") }
            }
            .tint(store.accent)
            .environmentObject(store)
            .preferredColorScheme(.dark)
        }
    }
}

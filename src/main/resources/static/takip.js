// Takip listesi yalnızca bu cihazda (localStorage) saklanır; üyelik ve telefon gerekmez.
const ANAHTAR = "indip.takip";

function oku() {
    try { return JSON.parse(localStorage.getItem(ANAHTAR)) || {}; } catch { return {}; }
}
function yaz(liste) {
    try { localStorage.setItem(ANAHTAR, JSON.stringify(liste)); }
    catch { alert("Tarayıcı kayda izin vermiyor."); }
}
function ekle(ust, etiket, metin) {
    const e = document.createElement(etiket);
    if (metin) e.textContent = metin;
    ust.appendChild(e);
    return e;
}

// Ürün sayfası: takip et / bırak
function urunSayfasi(alan, id) {
    // Telefonlu eski alarm bildirim gönderemediği için arayüzden gizlenir
    ekle(document.head, "style", ".alarm-form{display:none}");
    const eski = document.getElementById("alarm-listesi");
    if (eski) eski.closest("section").hidden = true;

    const kutu = ekle(alan, "div");
    const hedef = ekle(kutu, "input");
    hedef.type = "number";
    hedef.min = "1";
    hedef.placeholder = "Hedef fiyat (isteğe bağlı)";
    const kaydet = ekle(kutu, "button");
    const birak = ekle(kutu, "button", "Takibi bırak");
    kaydet.className = birak.className = "buy-button";

    function ciz() {
        const kayit = oku()[id];
        kaydet.textContent = kayit ? "Hedefi güncelle" : "Takip et";
        birak.hidden = !kayit;
        hedef.value = kayit?.hedef || "";
    }
    kaydet.onclick = () => { const l = oku(); l[id] = { hedef: Number(hedef.value) || null }; yaz(l); ciz(); };
    birak.onclick = () => { const l = oku(); delete l[id]; yaz(l); ciz(); };
    ciz();
}

// Ana sayfa: takip edilenler, yalnızca doğrulanmış fiyatla
async function anaSayfa(onceki) {
    const kayitlar = Object.entries(oku());
    if (!kayitlar.length) return;
    const bolum = document.createElement("section");
    bolum.className = "home-section";
    onceki.before(bolum);
    ekle(bolum, "h2", "Takip ettiklerim");
    try {
        const urunler = await (await fetch("/api/urunler")).json();
        for (const [id, kayit] of kayitlar) {
            const urun = urunler.find(u => String(u.id) === id);
            if (!urun) continue;
            const teklifler = await (await fetch(`/api/teklifler/urun/${id}/en-ucuz`)).json();
            const en = teklifler.find(t => t.lastCheckStatus === "SUCCESS");
            let metin = `${urun.name}: ` + (en ? `${en.price.toLocaleString("tr-TR")} TL` : "doğrulanmış fiyat yok");
            if (en && kayit.hedef && en.price <= kayit.hedef) metin += " · Hedef fiyatına ulaştı!";
            const a = ekle(bolum, "a", metin);
            a.href = `/urun.html?id=${id}`;
            a.className = "product-detail-link";
        }
    } catch {
        ekle(bolum, "p", "Takip listesi yüklenemedi.");
    }
}

const urunAlani = document.querySelector(".product-info");
const liste = document.getElementById("urun-listesi");
if (urunAlani) urunSayfasi(urunAlani, new URLSearchParams(location.search).get("id"));
else if (liste) anaSayfa(liste);

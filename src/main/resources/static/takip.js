// Favoriler backend'de saklanır (/api/favoriler). Üye girişi olmadığı için
// sahiplik, cihazda üretilen kalıcı bir kimlikle belirlenir; aynı tarayıcıda
// favoriler sayfa yenilense bile korunur. Hedef fiyatlar da backend'de
// favori kaydının targetPrice alanında tutulur (web ve iOS ortak).
const SAHIP_ANAHTAR = "indip.sahip";
const ESKI_TAKIP_ANAHTAR = "indip.takip";
const ESKI_HEDEF_ANAHTAR = "indip.hedef";

function sahipKey() {
    let key = localStorage.getItem(SAHIP_ANAHTAR);
    if (!key) {
        key = (window.crypto && crypto.randomUUID)
            ? crypto.randomUUID()
            : "cihaz-" + Date.now() + "-" + Math.random().toString(36).slice(2);
        localStorage.setItem(SAHIP_ANAHTAR, key);
    }
    return key;
}

// Hedef fiyatlar backend'de favori kaydının targetPrice alanında tutulur;
// web ve iOS aynı veriyi kullanır. Bu harita GET /api/favoriler yanıtından dolar.
let hedefMap = new Map(); // productId -> hedef fiyat

async function apiIstek(url, options = {}) {
    const cevap = await fetch(url, options);
    if (!cevap.ok) {
        let mesaj = "İstek başarısız (" + cevap.status + ")";
        try {
            const metin = await cevap.text();
            if (metin) mesaj = metin;
        } catch { /* yoksay */ }
        throw new Error(mesaj);
    }
    if (cevap.status === 204) return null;
    const metin = await cevap.text();
    return metin ? JSON.parse(metin) : null;
}

let favoriSet = new Set();
let favoriYukleme = null;
let tasimaYapildi = false;

// Eski localStorage takip listesini backend'e taşır (tek seferlik).
async function eskiTakibiTasi() {
    if (tasimaYapildi) return;
    tasimaYapildi = true;

    let eski = {};
    try { eski = JSON.parse(localStorage.getItem(ESKI_TAKIP_ANAHTAR)) || {}; }
    catch { eski = {}; }

    const idler = Object.keys(eski);
    if (idler.length === 0) return;

    const basarisiz = {};
    for (const id of idler) {
        const hedef = eski[id] && eski[id].hedef ? eski[id].hedef : null;
        try {
            await apiIstek("/api/favoriler", {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify({
                    sahip: sahipKey(),
                    productId: Number(id),
                    ...(hedef ? { targetPrice: hedef } : {})
                })
            });
        } catch (hata) {
            console.error("Eski favori taşınamadı:", id, hata);
            basarisiz[id] = eski[id];
        }
    }

    // Yalnızca tüm kayıtlar başarıyla aktarıldıysa eski liste silinir;
    // başarısız olanlar bir sonraki sayfa yüklemesinde tekrar denenir.
    if (Object.keys(basarisiz).length === 0) {
        localStorage.removeItem(ESKI_TAKIP_ANAHTAR);
    } else {
        localStorage.setItem(ESKI_TAKIP_ANAHTAR, JSON.stringify(basarisiz));
    }
}

let yerelHedefTasindi = false;

// Eski localStorage hedef fiyatlarını backend'e taşır (tek seferlik).
async function yerelHedefleriTasi() {
    if (yerelHedefTasindi) return;
    yerelHedefTasindi = true;

    let eski = {};
    try { eski = JSON.parse(localStorage.getItem(ESKI_HEDEF_ANAHTAR)) || {}; }
    catch { eski = {}; }

    const idler = Object.keys(eski);
    if (idler.length === 0) return;

    const basarisiz = {};
    for (const id of idler) {
        const hedef = Number(eski[id]);
        if (!(hedef > 0)) continue;
        try {
            await apiIstek("/api/favoriler", {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify({
                    sahip: sahipKey(),
                    productId: Number(id),
                    targetPrice: hedef
                })
            });
        } catch (hata) {
            console.error("Yerel hedef taşınamadı:", id, hata);
            basarisiz[id] = eski[id];
        }
    }

    if (Object.keys(basarisiz).length === 0) {
        localStorage.removeItem(ESKI_HEDEF_ANAHTAR);
    } else {
        localStorage.setItem(ESKI_HEDEF_ANAHTAR, JSON.stringify(basarisiz));
    }
}

async function favorileriYukle() {
    if (!favoriYukleme) {
        favoriYukleme = (async () => {
            await eskiTakibiTasi();
            await yerelHedefleriTasi();
            const liste = await apiIstek(
                "/api/favoriler?sahip=" + encodeURIComponent(sahipKey()));
            favoriSet = new Set((liste || []).map(f => String(f.productId)));
            hedefMap = new Map();
            (liste || []).forEach(f => {
                if (f.targetPrice != null) {
                    hedefMap.set(String(f.productId), f.targetPrice);
                }
            });
        })().catch(hata => { favoriYukleme = null; throw hata; });
    }
    return favoriYukleme;
}

function butonGuncelle(buton, id) {
    const varMi = favoriSet.has(String(id));
    buton.textContent = varMi
        ? "Favorilerde — çıkarmak için tıkla"
        : "Favorilere ekle";
    buton.classList.toggle("aktif", varMi);
}

async function favoriDegistir(productId, buton, mesajAlani) {
    const id = String(productId);
    if (buton) buton.disabled = true;

    try {
        await favorileriYukle();

        if (favoriSet.has(id)) {
            await apiIstek(
                "/api/favoriler?sahip=" + encodeURIComponent(sahipKey())
                    + "&productId=" + encodeURIComponent(id),
                { method: "DELETE" });
            favoriSet.delete(id);
            if (mesajAlani) {
                mesajAlani.style.color = "#718096";
                mesajAlani.textContent = "Favorilerden çıkarıldı.";
            }
        } else {
            await apiIstek("/api/favoriler", {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify({ sahip: sahipKey(), productId: Number(id) })
            });
            favoriSet.add(id);
            if (mesajAlani) {
                mesajAlani.style.color = "#159957";
                mesajAlani.textContent = "Favorilere eklendi.";
            }
        }

        document.querySelectorAll(".fav-button[data-product-id='" + id + "']")
            .forEach(b => butonGuncelle(b, id));
        document.querySelectorAll(".fav-satir[data-product-id='" + id + "']")
            .forEach(s => s.remove());
        document.querySelectorAll(".fav-cikart")
            .forEach(b => { b.hidden = !favoriSet.has(id); });

    } catch (hata) {
        console.error(hata);
        if (mesajAlani) {
            mesajAlani.style.color = "#E85D5D";
            mesajAlani.textContent = "İşlem yapılamadı. Lütfen tekrar dene.";
        } else {
            alert("Favori işlemi yapılamadı. Lütfen tekrar dene.");
        }
    } finally {
        if (buton) buton.disabled = false;
    }
}

// Ürün kartına favori butonu ekler (index.html kartları için)
function favoriButonuEkle(kart, productId) {
    const kutu = document.createElement("div");
    kutu.className = "fav-kutu";

    const buton = document.createElement("button");
    buton.type = "button";
    buton.className = "fav-button";
    buton.dataset.productId = String(productId);

    const mesaj = document.createElement("div");
    mesaj.className = "fav-mesaj";

    buton.onclick = () => favoriDegistir(productId, buton, mesaj);

    kutu.appendChild(buton);
    kutu.appendChild(mesaj);
    kart.appendChild(kutu);

    favorileriYukle()
        .then(() => butonGuncelle(buton, productId))
        .catch(hata => {
            console.error(hata);
            mesaj.textContent = "Favori durumu alınamadı.";
        });
}

function ekle(ust, etiket, metin) {
    const e = document.createElement(etiket);
    if (metin) e.textContent = metin;
    ust.appendChild(e);
    return e;
}

// Ürün sayfası: favori butonu + hedef fiyat (hedef cihazda saklanır)
function urunSayfasi(alan, id) {
    if (!id) return;

    // Telefonlu eski alarm bildirim gönderemediği için arayüzden gizlenir
    ekle(document.head, "style", ".alarm-form{display:none}");
    const eski = document.getElementById("alarm-listesi");
    if (eski) eski.closest("section").hidden = true;

    const kutu = ekle(alan, "div");
    kutu.className = "fav-kutu";

    const favBtn = document.createElement("button");
    favBtn.type = "button";
    favBtn.className = "fav-button";
    favBtn.dataset.productId = String(id);
    favBtn.onclick = () => favoriDegistir(id, favBtn, mesaj);
    kutu.appendChild(favBtn);

    const mesaj = ekle(kutu, "div");
    mesaj.className = "fav-mesaj";

    const satir = ekle(kutu, "div");
    satir.className = "fav-hedef-satir";

    const hedef = ekle(satir, "input");
    hedef.type = "number";
    hedef.min = "1";
    hedef.placeholder = "Hedef fiyat (isteğe bağlı)";

    const kaydet = ekle(satir, "button", "Hedefi kaydet");
    kaydet.className = "buy-button";

    const birak = ekle(satir, "button", "Favoriden çıkar");
    birak.className = "buy-button fav-cikart";

    function ciz() {
        favorileriYukle().then(() => {
            const varMi = favoriSet.has(String(id));
            favBtn.textContent = varMi
                ? "Favorilerde — çıkarmak için tıkla"
                : "Favorilere ekle";
            favBtn.classList.toggle("aktif", varMi);
            birak.hidden = !varMi;
        }).catch(hata => {
            console.error(hata);
            mesaj.textContent = "Favori durumu alınamadı.";
        });

        hedef.value = hedefMap.get(String(id)) || "";
    }

    kaydet.onclick = async () => {
        const deger = Number(hedef.value);
        if (!Number.isFinite(deger) || deger < 0) {
            mesaj.style.color = "#E85D5D";
            mesaj.textContent = "Geçerli bir hedef fiyat gir.";
            return;
        }

        kaydet.disabled = true;
        try {
            const varMi = favoriSet.has(String(id));
            if (deger <= 0 && !varMi) {
                hedefMap.delete(String(id));
                mesaj.style.color = "#718096";
                mesaj.textContent = "Hedef fiyat kaldırıldı.";
                return;
            }

            await apiIstek("/api/favoriler", {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify({
                    sahip: sahipKey(),
                    productId: Number(id),
                    targetPrice: deger > 0 ? deger : 0
                })
            });

            if (deger > 0) {
                hedefMap.set(String(id), deger);
                favoriSet.add(String(id));
                butonGuncelle(favBtn, id);
                document.querySelectorAll(".fav-cikart")
                    .forEach(b => { b.hidden = false; });
                mesaj.style.color = "#159957";
                mesaj.textContent = "Hedef fiyat kaydedildi.";
            } else {
                hedefMap.delete(String(id));
                mesaj.style.color = "#718096";
                mesaj.textContent = "Hedef fiyat kaldırıldı.";
            }
        } catch (hata) {
            console.error(hata);
            mesaj.style.color = "#E85D5D";
            mesaj.textContent = "İşlem yapılamadı. Lütfen tekrar dene.";
        } finally {
            kaydet.disabled = false;
        }
    };

    birak.onclick = () => favoriDegistir(id, favBtn, mesaj);

    ciz();
}

// Ana sayfa: favoriler backend'den listelenir
async function anaSayfa(onceki) {
    const bolum = document.getElementById("favoriler");
    const listeAlani = document.getElementById("favori-listesi");
    if (!bolum || !listeAlani) return;

    try {
        await favorileriYukle();
    } catch (hata) {
        console.error(hata);
        listeAlani.innerHTML =
            "<p>Favoriler yüklenemedi. Lütfen sayfayı yenile.</p>";
        return;
    }

    const idler = [...favoriSet];
    if (idler.length === 0) {
        listeAlani.innerHTML =
            "<p>Henüz favori ürünün yok. Ürün kartlarındaki veya ürün " +
            "sayfasındaki butonla ekleyebilirsin.</p>";
        return;
    }

    try {
        const urunler = await (await fetch("/api/urunler")).json();
        listeAlani.innerHTML = "";

        for (const id of idler) {
            const urun = urunler.find(u => String(u.id) === id);
            if (!urun) continue;

            let metin = urun.name + ": ";
            try {
                const teklifler = await (await fetch(
                    `/api/teklifler/urun/${id}/en-ucuz`)).json();
                const en = (teklifler || []).find(
                    t => t.lastCheckStatus === "SUCCESS");
                metin += en
                    ? `${en.price.toLocaleString("tr-TR")} TL`
                    : "doğrulanmış fiyat yok";
                if (en && hedefMap.get(id) && en.price <= hedefMap.get(id)) {
                    metin += " · Hedef fiyatına ulaştı!";
                }
            } catch {
                metin += "fiyat bilgisi alınamadı";
            }

            const satir = document.createElement("div");
            satir.className = "fav-satir";
            satir.dataset.productId = id;

            const a = document.createElement("a");
            a.href = `/urun.html?id=${id}`;
            a.className = "product-detail-link";
            a.textContent = metin;

            const btn = document.createElement("button");
            btn.type = "button";
            btn.className = "fav-button";
            btn.dataset.productId = id;
            btn.textContent = "Favoriden çıkar";
            btn.onclick = () => favoriDegistir(id, btn, null);

            satir.appendChild(a);
            satir.appendChild(btn);
            listeAlani.appendChild(satir);
        }
    } catch (hata) {
        console.error(hata);
        listeAlani.innerHTML = "<p>Favori listesi yüklenemedi.</p>";
    }
}

const urunAlani = document.querySelector(".product-info");
const liste = document.getElementById("urun-listesi");
const favoriBolum = document.getElementById("favoriler");
if (urunAlani) {
    urunSayfasi(urunAlani, new URLSearchParams(location.search).get("id"));
} else if (favoriBolum) {
    anaSayfa(favoriBolum);
} else if (liste) {
    anaSayfa(liste);
}

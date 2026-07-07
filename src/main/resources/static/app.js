// PriceDip frontend, no dependencies. Dynamic text always goes through
// textContent because titles and URLs come from outside.
"use strict";

// i18n

const I18N = {
  en: {
    tagline: "Self-hosted price tracking — real deals, no fake discounts.",
    productUrl: "Product URL",
    targetPrice: "Target price",
    optional: "(optional)",
    track: "Track",
    adding: "Adding…",
    added: "Tracking started — first check is running.",
    history: "History",
    historyTitle: "Show price history",
    target: "Target",
    targetBtnTitle: "Set or change the target price",
    checkNow: "Check now",
    checkNowTitle: "Check the price now",
    teachSelector: "Teach selector",
    teachSelectorTitle: "Supply a CSS selector",
    pause: "Pause",
    resume: "Resume",
    deleteBtn: "Delete",
    deleteTitle: "Stop tracking",
    confirmDelete: (name) => `Stop tracking "${name}"?`,
    statusACTIVE: "✓ Active",
    statusPAUSED: "⏸ Paused",
    statusNEEDS_HINT: "⚠ Needs hint",
    statusEXTRACTION_FAILED: "✗ Extraction failed",
    emptyList: "Nothing tracked yet — add a product URL above.",
    loadFail: (msg) => `Could not load products: ${msg}`,
    metaTarget: (price) => `target ${price}`,
    outOfStock: "out of stock",
    metaChecked: (ago) => `checked ${ago}`,
    justNow: "just now",
    minAgo: (n) => `${n} min ago`,
    hoursAgo: (n) => `${n} h ago`,
    daysAgo: (n) => `${n} d ago`,
    days7: "7 days",
    days30: "30 days",
    days90: "90 days",
    windowGroup: "History window",
    dataTable: "Data table",
    thChecked: "Checked",
    thPrice: "Price",
    thInStock: "In stock",
    yes: "yes",
    no: "no",
    chartEmpty: "No price data in this window yet.",
    historyFail: (msg) => `Could not load history: ${msg}`,
    chartAria: (n) => `Price history, ${n} checks`,
    chartTarget: "target",
    hintTitle: "Teach PriceDip this shop",
    hintHelp: "Open the product page, right-click the price → Inspect, copy a CSS selector "
      + "for the price element. PriceDip verifies it against the live page before "
      + "storing it for the whole domain.",
    cssSelector: "CSS selector",
    priceRegex: "Price regex",
    regexHint: "(optional, first group wins)",
    cancel: "Cancel",
    verifySave: "Verify & save",
    verifying: "Verifying against the live page…",
    verified: (price) => `Verified! Extracted price: ${price}.`,
    targetTitle: "Target price",
    targetHelp: "You'll be alerted when the price drops to this value or below. "
      + "Alerts always use the latest target you save here.",
    clearTarget: "Clear target",
    save: "Save",
    saving: "Saving…",
    positivePrice: "Enter a positive price (or use Clear target).",
    langToggleTitle: "Türkçeye geç",
  },
  tr: {
    tagline: "Kendi sunucunda fiyat takibi — gerçek fırsatlar, sahte indirim yok.",
    productUrl: "Ürün adresi (URL)",
    targetPrice: "Hedef fiyat",
    optional: "(isteğe bağlı)",
    track: "Takip et",
    adding: "Ekleniyor…",
    added: "Takip başladı — ilk kontrol çalışıyor.",
    history: "Geçmiş",
    historyTitle: "Fiyat geçmişini göster",
    target: "Hedef",
    targetBtnTitle: "Hedef fiyatı belirle veya değiştir",
    checkNow: "Şimdi kontrol et",
    checkNowTitle: "Fiyatı şimdi kontrol et",
    teachSelector: "Seçici öğret",
    teachSelectorTitle: "CSS seçici girin",
    pause: "Duraklat",
    resume: "Devam ettir",
    deleteBtn: "Sil",
    deleteTitle: "Takibi durdur",
    confirmDelete: (name) => `"${name}" takibi durdurulsun mu?`,
    statusACTIVE: "✓ Aktif",
    statusPAUSED: "⏸ Duraklatıldı",
    statusNEEDS_HINT: "⚠ İpucu gerekli",
    statusEXTRACTION_FAILED: "✗ Fiyat okunamadı",
    emptyList: "Henüz ürün yok — yukarıya bir ürün adresi ekleyin.",
    loadFail: (msg) => `Ürünler yüklenemedi: ${msg}`,
    metaTarget: (price) => `hedef ${price}`,
    outOfStock: "stokta yok",
    metaChecked: (ago) => `kontrol: ${ago}`,
    justNow: "az önce",
    minAgo: (n) => `${n} dk önce`,
    hoursAgo: (n) => `${n} sa önce`,
    daysAgo: (n) => `${n} gün önce`,
    days7: "7 gün",
    days30: "30 gün",
    days90: "90 gün",
    windowGroup: "Geçmiş aralığı",
    dataTable: "Veri tablosu",
    thChecked: "Kontrol zamanı",
    thPrice: "Fiyat",
    thInStock: "Stokta",
    yes: "evet",
    no: "hayır",
    chartEmpty: "Bu aralıkta henüz fiyat verisi yok.",
    historyFail: (msg) => `Geçmiş yüklenemedi: ${msg}`,
    chartAria: (n) => `Fiyat geçmişi, ${n} kontrol`,
    chartTarget: "hedef",
    hintTitle: "PriceDip'e bu mağazayı öğret",
    hintHelp: "Ürün sayfasını açın, fiyata sağ tıklayıp İncele'yi seçin ve fiyat öğesinin "
      + "CSS seçicisini kopyalayın. PriceDip, kaydetmeden önce seçiciyi canlı sayfada doğrular.",
    cssSelector: "CSS seçici",
    priceRegex: "Fiyat regex'i",
    regexHint: "(isteğe bağlı, ilk grup kullanılır)",
    cancel: "İptal",
    verifySave: "Doğrula ve kaydet",
    verifying: "Canlı sayfada doğrulanıyor…",
    verified: (price) => `Doğrulandı! Bulunan fiyat: ${price}.`,
    targetTitle: "Hedef fiyat",
    targetHelp: "Fiyat bu değere veya altına düştüğünde bildirim alırsınız. "
      + "Uyarılar her zaman burada kaydettiğiniz son hedefi kullanır.",
    clearTarget: "Hedefi kaldır",
    save: "Kaydet",
    saving: "Kaydediliyor…",
    positivePrice: "Pozitif bir fiyat girin (veya Hedefi kaldır'ı kullanın).",
    langToggleTitle: "Switch to English",
  },
};

const LANG_KEY = "pricedip.lang";
let lang = localStorage.getItem(LANG_KEY)
  || ((navigator.language || "").toLowerCase().startsWith("tr") ? "tr" : "en");

function t(key, ...args) {
  const entry = (I18N[lang] && I18N[lang][key]) ?? I18N.en[key] ?? key;
  return typeof entry === "function" ? entry(...args) : entry;
}

function applyStaticTranslations(root = document) {
  document.documentElement.lang = lang;
  root.querySelectorAll("[data-i18n]").forEach((el) => {
    el.textContent = t(el.dataset.i18n);
  });
  root.querySelectorAll("[data-i18n-title]").forEach((el) => {
    el.title = t(el.dataset.i18nTitle);
  });
  const toggle = document.getElementById("lang-toggle");
  toggle.textContent = lang === "tr" ? "EN" : "TR";
  toggle.title = t("langToggleTitle");
}

document.getElementById("lang-toggle").addEventListener("click", () => {
  lang = lang === "tr" ? "en" : "tr";
  localStorage.setItem(LANG_KEY, lang);
  applyStaticTranslations();
  refresh();
});

// api client

const api = {
  async list() { return getJson("/api/products"); },
  async create(url, targetPrice) {
    return sendJson("POST", "/api/products", { url, targetPrice: targetPrice || null });
  },
  async history(id, window) { return getJson(`/api/products/${id}/history?window=${window}`); },
  async update(id, patch) { return sendJson("PATCH", `/api/products/${id}`, patch); },
  async check(id) { return fetch(`/api/products/${id}/check`, { method: "POST" }); },
  async remove(id) { return fetch(`/api/products/${id}`, { method: "DELETE" }); },
  async hint(id, cssSelector, priceRegex) {
    return sendJson("POST", `/api/products/${id}/hint`, { cssSelector, priceRegex: priceRegex || null });
  },
};

async function getJson(url) {
  const res = await fetch(url);
  if (!res.ok) throw await asError(res);
  return res.json();
}

async function sendJson(method, url, body) {
  const res = await fetch(url, {
    method,
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(body),
  });
  if (!res.ok) throw await asError(res);
  return res.json();
}

async function asError(res) {
  try {
    const body = await res.json();
    const fields = body.fieldErrors ? " " + Object.values(body.fieldErrors).join("; ") : "";
    return new Error((body.message || res.statusText) + fields);
  } catch {
    return new Error(res.statusText || `HTTP ${res.status}`);
  }
}

// product list

const listEl = document.getElementById("product-list");
const template = document.getElementById("product-template");
const openCharts = new Map(); // productId -> selected window

async function refresh() {
  let products;
  try {
    products = await api.list();
  } catch (e) {
    listEl.replaceChildren(emptyState(t("loadFail", e.message)));
    return;
  }
  if (products.length === 0) {
    listEl.replaceChildren(emptyState(t("emptyList")));
    return;
  }
  listEl.replaceChildren(...products.map(renderProduct));
  for (const [id, win] of openCharts) {
    const panel = listEl.querySelector(`[data-id="${id}"] .chart-panel`);
    if (panel) {
      panel.classList.remove("hidden");
      panel.querySelectorAll(".chart-filters button").forEach((b) =>
        b.classList.toggle("selected", b.dataset.window === win));
      loadChart(id, win);
    }
  }
}

function emptyState(text) {
  const p = document.createElement("p");
  p.className = "empty-state";
  p.textContent = text;
  return p;
}

function renderProduct(p) {
  const node = template.content.cloneNode(true).firstElementChild;
  node.dataset.id = p.id;
  applyStaticTranslations(node);
  node.querySelector(".chart-filters").setAttribute("aria-label", t("windowGroup"));

  node.querySelector(".product-title").textContent = p.title || p.domain;
  const link = node.querySelector(".product-url");
  link.textContent = p.url;
  link.href = p.url;

  node.querySelector(".current-price").textContent =
    p.currentPrice != null ? formatPrice(p.currentPrice, p.currency) : "—";
  node.querySelector(".price-meta").textContent = priceMeta(p);

  const badge = node.querySelector(".status-badge");
  badge.textContent = t("status" + p.status) || p.status;
  badge.classList.add(`status-${p.status}`);

  const pauseBtn = node.querySelector(".act-pause");
  pauseBtn.textContent = p.status === "PAUSED" ? t("resume") : t("pause");
  pauseBtn.addEventListener("click", () =>
    act(() => api.update(p.id, { paused: p.status !== "PAUSED" })));

  node.querySelector(".act-target").addEventListener("click", () => openTargetDialog(p));

  node.querySelector(".act-check").addEventListener("click", (ev) => {
    ev.target.disabled = true;
    act(() => api.check(p.id), 4000); // give the worker a moment before refreshing
  });

  node.querySelector(".act-delete").addEventListener("click", () => {
    if (confirm(t("confirmDelete", p.title || p.url))) act(() => api.remove(p.id));
  });

  const hintBtn = node.querySelector(".act-hint");
  if (p.status === "NEEDS_HINT" || p.status === "EXTRACTION_FAILED") {
    hintBtn.classList.remove("hidden");
    hintBtn.addEventListener("click", () => openHintDialog(p));
  }

  node.querySelector(".act-chart").addEventListener("click", () => {
    const panel = node.querySelector(".chart-panel");
    const show = panel.classList.toggle("hidden") === false;
    if (show) {
      openCharts.set(p.id, openCharts.get(p.id) || "30d");
      loadChart(p.id, openCharts.get(p.id));
    } else {
      openCharts.delete(p.id);
    }
  });

  node.querySelectorAll(".chart-filters button").forEach((btn) =>
    btn.addEventListener("click", () => {
      node.querySelectorAll(".chart-filters button").forEach((b) => b.classList.remove("selected"));
      btn.classList.add("selected");
      openCharts.set(p.id, btn.dataset.window);
      loadChart(p.id, btn.dataset.window);
    }));

  return node;
}

function priceMeta(p) {
  const parts = [];
  if (p.targetPrice != null) parts.push(t("metaTarget", formatPrice(p.targetPrice, p.currency)));
  if (p.inStock === false) parts.push(t("outOfStock"));
  if (p.lastCheckedAt) parts.push(t("metaChecked", relativeTime(p.lastCheckedAt)));
  return parts.join(" · ");
}

async function act(fn, delayMs = 300) {
  try { await fn(); } catch (e) { alert(e.message); }
  setTimeout(refresh, delayMs);
}

function formatPrice(value, currency) {
  if (currency && /^[A-Z]{3}$/.test(currency)) {
    try {
      return new Intl.NumberFormat(lang, { style: "currency", currency }).format(value);
    } catch { /* unknown code — fall through */ }
  }
  const n = new Intl.NumberFormat(lang, { minimumFractionDigits: 2 }).format(value);
  return currency ? `${n} ${currency}` : n;
}

function relativeTime(iso) {
  const diffSec = (Date.now() - new Date(iso).getTime()) / 1000;
  if (diffSec < 90) return t("justNow");
  if (diffSec < 3600) return t("minAgo", Math.round(diffSec / 60));
  if (diffSec < 86400) return t("hoursAgo", Math.round(diffSec / 3600));
  return t("daysAgo", Math.round(diffSec / 86400));
}

// add form

const addForm = document.getElementById("add-form");
const addMessage = document.getElementById("add-message");

addForm.addEventListener("submit", async (ev) => {
  ev.preventDefault();
  addMessage.classList.remove("error");
  addMessage.textContent = t("adding");
  try {
    await api.create(
      document.getElementById("add-url").value.trim(),
      parseFloat(document.getElementById("add-target").value) || null);
    addMessage.textContent = t("added");
    addForm.reset();
    setTimeout(refresh, 300);
    setTimeout(refresh, 5000); // pick up the first check's result
  } catch (e) {
    addMessage.classList.add("error");
    addMessage.textContent = e.message;
  }
});

// target price dialog

const targetDialog = document.getElementById("target-dialog");
const targetMessage = document.getElementById("target-message");
let targetProductId = null;

function openTargetDialog(p) {
  targetProductId = p.id;
  targetMessage.textContent = "";
  targetMessage.classList.remove("error");
  document.getElementById("target-input").value = p.targetPrice ?? "";
  document.getElementById("target-clear").disabled = p.targetPrice == null;
  targetDialog.showModal();
}

document.getElementById("target-cancel").addEventListener("click", () => targetDialog.close());

document.getElementById("target-save").addEventListener("click", async () => {
  const value = parseFloat(document.getElementById("target-input").value);
  if (!(value > 0)) {
    targetMessage.classList.add("error");
    targetMessage.textContent = t("positivePrice");
    return;
  }
  await saveTarget({ targetPrice: value });
});

document.getElementById("target-clear").addEventListener("click", async () => {
  await saveTarget({ clearTargetPrice: true });
});

async function saveTarget(patch) {
  targetMessage.classList.remove("error");
  targetMessage.textContent = t("saving");
  try {
    await api.update(targetProductId, patch);
    targetDialog.close();
    refresh();
  } catch (e) {
    targetMessage.classList.add("error");
    targetMessage.textContent = e.message;
  }
}

// hint dialog

const hintDialog = document.getElementById("hint-dialog");
const hintMessage = document.getElementById("hint-message");
let hintProductId = null;

function openHintDialog(p) {
  hintProductId = p.id;
  hintMessage.textContent = "";
  hintMessage.classList.remove("error");
  document.getElementById("hint-selector").value = "";
  document.getElementById("hint-regex").value = "";
  hintDialog.showModal();
}

document.getElementById("hint-cancel").addEventListener("click", () => hintDialog.close());

document.getElementById("hint-verify").addEventListener("click", async () => {
  const selector = document.getElementById("hint-selector").value.trim();
  if (!selector) return;
  hintMessage.classList.remove("error");
  hintMessage.textContent = t("verifying");
  try {
    const result = await api.hint(hintProductId, selector,
      document.getElementById("hint-regex").value.trim());
    hintMessage.textContent = t("verified", result.extractedPrice) + " " + result.message;
    setTimeout(() => { hintDialog.close(); refresh(); }, 2500);
  } catch (e) {
    hintMessage.classList.add("error");
    hintMessage.textContent = e.message;
  }
});

// price history chart (hand-rolled SVG)

const CHART = { w: 840, h: 260, top: 14, right: 16, bottom: 30, left: 64 };

async function loadChart(productId, window) {
  const host = listEl.querySelector(`[data-id="${productId}"] .chart-host`);
  const tableEl = listEl.querySelector(`[data-id="${productId}"] .data-table table`);
  if (!host) return;

  let points;
  try {
    points = await api.history(productId, window);
  } catch (e) {
    host.replaceChildren(chartEmpty(t("historyFail", e.message)));
    return;
  }
  if (points.length === 0) {
    host.replaceChildren(chartEmpty(t("chartEmpty")));
    tableEl.replaceChildren();
    return;
  }

  const products = await api.list();
  const product = products.find((p) => p.id === productId) || {};
  host.replaceChildren(buildChart(points, product));
  buildTable(tableEl, points, product);
}

function chartEmpty(text) {
  const div = document.createElement("div");
  div.className = "chart-empty";
  div.textContent = text;
  return div;
}

function buildChart(points, product) {
  const { w, h, top, right, bottom, left } = CHART;
  const plotW = w - left - right;
  const plotH = h - top - bottom;

  const xs = points.map((p) => new Date(p.checkedAt).getTime());
  const ys = points.map((p) => Number(p.price));
  const xMin = Math.min(...xs), xMax = Math.max(...xs);
  let yMin = Math.min(...ys), yMax = Math.max(...ys);
  if (product.targetPrice != null) {
    yMin = Math.min(yMin, Number(product.targetPrice));
    yMax = Math.max(yMax, Number(product.targetPrice));
  }
  const pad = (yMax - yMin) * 0.12 || yMax * 0.05 || 1;
  yMin -= pad; yMax += pad;

  const x = (tm) => xMax === xMin ? left + plotW / 2 : left + ((tm - xMin) / (xMax - xMin)) * plotW;
  const y = (v) => top + plotH - ((v - yMin) / (yMax - yMin)) * plotH;

  const svg = el("svg", {
    viewBox: `0 0 ${w} ${h}`,
    role: "img",
    "aria-label": t("chartAria", points.length),
  });

  // grid lines and y labels
  for (let i = 0; i <= 3; i++) {
    const v = yMin + ((yMax - yMin) * i) / 3;
    const gy = y(v);
    svg.append(
      el("line", { x1: left, x2: w - right, y1: gy, y2: gy, stroke: "var(--gridline)", "stroke-width": 1 }),
      text(formatPrice(round2(v), product.currency), left - 8, gy + 4, "end"));
  }
  // x labels: first / middle / last
  const xTicks = [0, Math.floor((points.length - 1) / 2), points.length - 1];
  for (const i of new Set(xTicks)) {
    svg.append(text(shortDate(xs[i]), x(xs[i]), h - bottom + 18, i === 0 ? "start" : i === points.length - 1 ? "end" : "middle"));
  }

  // target reference line
  if (product.targetPrice != null) {
    const ty = y(Number(product.targetPrice));
    svg.append(
      el("line", { x1: left, x2: w - right, y1: ty, y2: ty, stroke: "var(--muted)", "stroke-width": 1, "stroke-dasharray": "5 4" }),
      text(t("chartTarget"), w - right - 2, ty - 5, "end"));
  }

  // price line
  const lineTo = (p, i) => `${i === 0 ? "M" : "L"}${x(xs[i]).toFixed(1)},${y(ys[i]).toFixed(1)}`;
  svg.append(el("path", {
    d: points.map((p, i) => lineTo(p, i)).join(""),
    fill: "none", stroke: "var(--series-1)", "stroke-width": 2,
    "stroke-linejoin": "round", "stroke-linecap": "round",
  }));
  if (points.length === 1) {
    svg.append(el("circle", { cx: x(xs[0]), cy: y(ys[0]), r: 4, fill: "var(--series-1)" }));
  }

  // hover: crosshair, marker, tooltip
  const crosshair = el("line", { y1: top, y2: top + plotH, stroke: "var(--baseline)", "stroke-width": 1, visibility: "hidden" });
  const marker = el("circle", { r: 4.5, fill: "var(--series-1)", stroke: "var(--surface-1)", "stroke-width": 2, visibility: "hidden" });
  const overlay = el("rect", { x: left, y: top, width: plotW, height: plotH, fill: "transparent" });
  svg.append(crosshair, marker, overlay);

  const tooltip = document.createElement("div");
  tooltip.className = "chart-tooltip hidden";
  const ttValue = document.createElement("span");
  ttValue.className = "tt-value";
  const ttDate = document.createElement("span");
  ttDate.className = "tt-date";
  tooltip.append(ttValue, ttDate);

  const wrapper = document.createElement("div");
  wrapper.style.position = "relative";
  wrapper.append(svg, tooltip);

  overlay.addEventListener("pointermove", (ev) => {
    const rect = svg.getBoundingClientRect();
    const px = ((ev.clientX - rect.left) / rect.width) * w;
    let nearest = 0;
    for (let i = 1; i < xs.length; i++) {
      if (Math.abs(x(xs[i]) - px) < Math.abs(x(xs[nearest]) - px)) nearest = i;
    }
    const cx = x(xs[nearest]), cy = y(ys[nearest]);
    crosshair.setAttribute("x1", cx);
    crosshair.setAttribute("x2", cx);
    crosshair.setAttribute("visibility", "visible");
    marker.setAttribute("cx", cx);
    marker.setAttribute("cy", cy);
    marker.setAttribute("visibility", "visible");

    ttValue.textContent = formatPrice(ys[nearest], product.currency)
      + (points[nearest].inStock ? "" : " · " + t("outOfStock"));
    ttDate.textContent = new Date(xs[nearest]).toLocaleString(lang);
    tooltip.classList.remove("hidden");
    const leftPx = (cx / w) * rect.width;
    tooltip.style.left = `${Math.min(leftPx + 12, rect.width - tooltip.offsetWidth - 4)}px`;
    tooltip.style.top = `${(cy / h) * rect.height - 40}px`;
  });
  overlay.addEventListener("pointerleave", () => {
    crosshair.setAttribute("visibility", "hidden");
    marker.setAttribute("visibility", "hidden");
    tooltip.classList.add("hidden");
  });

  return wrapper;
}

function buildTable(tableEl, points, product) {
  tableEl.replaceChildren();
  const head = document.createElement("tr");
  for (const label of [t("thChecked"), t("thPrice"), t("thInStock")]) {
    const th = document.createElement("th");
    th.textContent = label;
    head.append(th);
  }
  tableEl.append(head);
  for (const p of [...points].reverse()) {
    const tr = document.createElement("tr");
    for (const value of [new Date(p.checkedAt).toLocaleString(lang),
        formatPrice(p.price, product.currency), p.inStock ? t("yes") : t("no")]) {
      const td = document.createElement("td");
      td.textContent = value;
      tr.append(td);
    }
    tableEl.append(tr);
  }
}

// svg helpers
function el(tag, attrs) {
  const node = document.createElementNS("http://www.w3.org/2000/svg", tag);
  for (const [k, v] of Object.entries(attrs)) node.setAttribute(k, v);
  return node;
}

function text(content, xPos, yPos, anchor) {
  const node = el("text", {
    x: xPos, y: yPos, "text-anchor": anchor,
    fill: "var(--muted)", "font-size": 11,
  });
  node.style.fontVariantNumeric = "tabular-nums";
  node.textContent = content;
  return node;
}

const round2 = (v) => Math.round(v * 100) / 100;
const shortDate = (tm) => new Date(tm).toLocaleDateString(lang, { month: "short", day: "numeric" });

// boot
applyStaticTranslations();
refresh();
setInterval(refresh, 60_000);

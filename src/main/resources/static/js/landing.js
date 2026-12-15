/* NIET · главная страница: выбор языка, мобильное меню, эффекты. */
(function () {
    "use strict";

    var translations = window.NIET_TRANSLATIONS || {};
    var labels = { ru: "RU", ky: "KG", en: "EN" };
    var overlay = document.getElementById("languageOverlay");
    var navigation = document.getElementById("navigation");
    var menuButton = document.getElementById("menuButton");

    function setLanguage(language) {
        var dict = translations[language];
        if (!dict) return;
        try { localStorage.setItem("nietLanguage", language); } catch (e) { /* приватный режим */ }
        document.documentElement.lang = language;
        document.querySelectorAll("[data-i18n]").forEach(function (el) {
            var text = dict[el.getAttribute("data-i18n")];
            if (text) el.textContent = text;
        });
        document.getElementById("currentLanguage").textContent = labels[language];
        closeLanguageSelector();
    }

    function showLanguageSelector() {
        overlay.hidden = false;
        requestAnimationFrame(function () { overlay.classList.add("is-open"); });
        var first = overlay.querySelector("[data-lang]");
        if (first) first.focus();
    }

    function closeLanguageSelector() {
        overlay.classList.remove("is-open");
        overlay.hidden = true;
    }

    function setMenu(open) {
        navigation.classList.toggle("active", open);
        menuButton.setAttribute("aria-expanded", String(open));
    }

    /* Кнопки */
    overlay.querySelectorAll("[data-lang]").forEach(function (btn) {
        btn.addEventListener("click", function () { setLanguage(btn.getAttribute("data-lang")); });
    });
    document.getElementById("languageButton").addEventListener("click", showLanguageSelector);
    menuButton.addEventListener("click", function () {
        setMenu(!navigation.classList.contains("active"));
    });
    navigation.querySelectorAll("a").forEach(function (link) {
        link.addEventListener("click", function () { setMenu(false); });
    });
    document.addEventListener("keydown", function (e) {
        if (e.key === "Escape") {
            setMenu(false);
            if (!overlay.hidden && localStorage.getItem("nietLanguage")) closeLanguageSelector();
        }
    });

    /* Тень у меню после прокрутки */
    var header = document.querySelector(".lp-nav");
    function onScroll() { header.classList.toggle("is-scrolled", window.scrollY > 8); }
    window.addEventListener("scroll", onScroll, { passive: true });
    onScroll();

    /* Түндүк в первом экране чуть следует за мышью */
    var visual = document.querySelector(".lp-visual");
    var reduce = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
    if (visual && !reduce && window.matchMedia("(pointer: fine)").matches) {
        window.addEventListener("mousemove", function (e) {
            var x = (e.clientX / window.innerWidth - 0.5) * 2;
            var y = (e.clientY / window.innerHeight - 0.5) * 2;
            visual.style.setProperty("--mx", x.toFixed(3));
            visual.style.setProperty("--my", y.toFixed(3));
        }, { passive: true });
    }

    /* Язык: сохранённый или окно выбора */
    var saved = null;
    try { saved = localStorage.getItem("nietLanguage"); } catch (e) { /* ничего */ }
    if (saved && translations[saved]) setLanguage(saved);
    else showLanguageSelector();
})();

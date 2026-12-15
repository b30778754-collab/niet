/* NIET · общие эффекты: появление блоков при прокрутке.
   Подключается в <head> БЕЗ defer, чтобы класс et-js появился до отрисовки. */
(function () {
    "use strict";

    var root = document.documentElement;
    root.classList.add("et-js");

    function start() {
        var items = document.querySelectorAll(".et-reveal");
        if (!("IntersectionObserver" in window)) {
            items.forEach(function (el) { el.classList.add("is-in"); });
            return;
        }
        var observer = new IntersectionObserver(function (entries) {
            entries.forEach(function (entry) {
                if (entry.isIntersecting) {
                    entry.target.classList.add("is-in");
                    observer.unobserve(entry.target);
                }
            });
        }, { threshold: 0.12, rootMargin: "0px 0px -40px 0px" });
        items.forEach(function (el) { observer.observe(el); });

        /* Лента: карточки появляются друг за другом. */
        document.querySelectorAll(".nt-list > .nt-card").forEach(function (card, i) {
            card.style.setProperty("--et-delay", Math.min(i, 6) * 70 + "ms");
        });
    }

    if (document.readyState === "loading") {
        document.addEventListener("DOMContentLoaded", start);
    } else {
        start();
    }
})();

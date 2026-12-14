(() => {
    const badge = document.querySelector('[data-niet-messages] .nt-unread');
    if (!badge) return;
    let busy = false;

    async function refresh() {
        if (document.hidden || busy) return;
        busy = true;
        try {
            const response = await fetch('/api/messages/unread', {cache: 'no-store'});
            if (!response.ok || response.redirected) return;
            const {count} = await response.json();
            badge.hidden = !count;
            badge.textContent = count > 99 ? '99+' : String(count);
            badge.setAttribute('aria-label', 'Непрочитанных сообщений: ' + count);
        } catch {
            // The navigation is usable while the network is unavailable.
        } finally {
            busy = false;
        }
    }

    refresh();
    setInterval(refresh, 15000);
    document.addEventListener('visibilitychange', refresh);
})();

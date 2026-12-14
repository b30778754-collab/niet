(() => {
  const links = document.querySelectorAll('[data-messages-link]');
  if (!links.length) return;
  const icon = '<svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" aria-hidden="true"><path d="M21 11.5a8.5 8.5 0 0 1-8.5 8.5H4l-2 2V11.5a9.5 9.5 0 0 1 19 0Z"/><path d="M7 9h10M7 13h7"/></svg>';
  for (const link of links) {
    link.insertAdjacentHTML('afterbegin', icon);
    const badge=document.createElement('span'); badge.className='message-nav-badge'; badge.hidden=true; link.append(badge);
  }
  let busy=false;
  async function refresh(){
    if(document.hidden||busy)return;busy=true;
    try{const response=await fetch('/api/messages/unread',{headers:{Accept:'application/json'},cache:'no-store'});
      if(response.ok&&!response.redirected){const {count}=await response.json();for(const link of links){const badge=link.querySelector('.message-nav-badge');badge.hidden=!count;badge.textContent=count>99?'99+':count;link.setAttribute('aria-label',count?'Сообщения: непрочитанных '+count:'Сообщения');}}
    }catch{/* Keep navigation usable when the network is unavailable. */}finally{busy=false;}
  }
  refresh();setInterval(refresh,15000);
})();

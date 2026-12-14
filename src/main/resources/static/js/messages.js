(() => {
  'use strict';
  const $ = id => document.getElementById(id);
  const me = Number(document.body.dataset.userId);
  const roles = {ORGANIZATION:'Организация', VOLUNTEER:'Волонтёр', INTERNSHIP_STUDENT:'Студент · стажировка', PRACTICE_STUDENT:'Студент · практика', HELP_SEEKER:'Нужна помощь'};
  const csrf = document.querySelector('meta[name="_csrf"]').content;
  const csrfHeader = document.querySelector('meta[name="_csrf_header"]').content;
  let mode = 'chats', selected = null, generation = 0, contactGeneration = 0;
  let items = [], shown = new Map(), page = 0, canLoadMore = false, loading = false, sending = false, polling = false;
  const drafts = new Map();
  let contactSignature = '', messageSignature = '';
  function feedback(message) { $('feedback').textContent = message; $('feedback').hidden = !message; }
  async function api(path, options = {}) {
    const response = await fetch('/api/messages' + path, {
      ...options, headers: {'Accept':'application/json', 'Content-Type':'application/json', [csrfHeader]:csrf, ...options.headers}, cache:'no-store'
    });
    if (response.redirected || response.status === 401) {
      throw new Error('Сеанс завершён. Войдите в аккаунт заново; перед этим скопируйте неотправленный текст.');
    }
    if (!response.ok) {
      const errors = {400:'Проверьте сообщение: от 1 до 2000 символов.',403:'Действие недоступно. Обновите страницу и войдите снова.',404:'Пользователь не найден.'};
      throw new Error(errors[response.status] || 'Не удалось выполнить действие. Попробуйте ещё раз.');
    }
    return response.json();
  }
  function node(tag, className, text) { const el=document.createElement(tag); if(className)el.className=className; if(text!=null)el.textContent=text; return el; }
  function time(value) { return new Date(value).toLocaleTimeString('ru-RU',{hour:'2-digit',minute:'2-digit'}); }
  function nameInitial(name) { return Array.from(name.trim())[0]?.toUpperCase() || 'К'; }
  function renderContacts() {
    const signature = JSON.stringify([mode,items,selected?.id,$('search').value,canLoadMore]);
    if(signature===contactSignature)return;
    contactSignature=signature;
    const list=$('contact-list'); list.replaceChildren();
    const q=$('search').value.trim().toLocaleLowerCase('ru');
    const filtered=items.filter(item => mode==='people' || item.person.name.toLocaleLowerCase('ru').includes(q));
    for(const item of filtered) {
      const person=mode==='people'?item:item.person;
      const button=node('button','contact'+(selected?.id===person.id?' selected':''));
      button.type='button'; button.setAttribute('aria-label','Открыть диалог: '+person.name);
      const avatar=node('span','avatar',nameInitial(person.name));
      const copy=node('span','contact-copy'); copy.append(node('strong','contact-name',person.name));
      copy.append(node('span','contact-preview',mode==='people' ? [roles[person.role],person.city].filter(Boolean).join(' · ') : item.lastMessage.body));
      button.append(avatar,copy);
      if(mode==='chats') {
        const meta=node('span','contact-meta');
        const date=new Date(item.lastMessage.sentAt);
        meta.append(node('time','',date.toDateString()===new Date().toDateString()?time(item.lastMessage.sentAt):date.toLocaleDateString('ru-RU',{day:'numeric',month:'short'})));
        if(item.unread)meta.append(node('span','unread',item.unread>99?'99+':item.unread));
        button.append(meta);
      }
      button.addEventListener('click',()=>openThread(person)); list.append(button);
    }
    if(!filtered.length)list.append(node('p','list-note', mode==='people'?'Пользователи не найдены. Попробуйте другое имя.':'Здесь появятся ваши диалоги. Нажмите «Найти человека», чтобы начать общение.'));
    $('more-contacts').hidden=!canLoadMore;
  }
  async function loadContacts(append=false) {
    const version=++contactGeneration, currentMode=mode;
    const nextPage=append?page+1:0;
    const url=currentMode==='people'?'/people?q='+encodeURIComponent($('search').value.trim()):'/conversations?';
    const data=await api(url+(url.endsWith('?')?'':'&')+'page='+nextPage);
    if(version!==contactGeneration || currentMode!==mode)return;
    items=append?items.concat(data):data; page=nextPage; canLoadMore=data.length===30; renderContacts();
  }
  async function changeMode(next) {
    mode=next; $('search').value='';
    $('tab-chats').classList.toggle('selected',mode==='chats'); $('tab-people').classList.toggle('selected',mode==='people');
    $('tab-chats').setAttribute('aria-pressed',mode==='chats'); $('tab-people').setAttribute('aria-pressed',mode==='people');
    items=[]; canLoadMore=false; renderContacts();
    try { await loadContacts(); } catch(error) { feedback(error.message); }
    $('search').focus();
  }
  function renderMessages(readThrough) {
    const signature=JSON.stringify([[...shown.values()],readThrough]);
    if(signature===messageSignature)return;
    messageSignature=signature;
    const list=$('message-list'); list.replaceChildren(); let date='';
    const sorted=[...shown.values()].sort((a,b)=>a.id-b.id);
    for(const message of sorted) {
      const day=new Date(message.sentAt).toLocaleDateString('ru-RU',{day:'numeric',month:'long',year:'numeric'});
      if(day!==date){list.append(node('div','date-divider',day));date=day;}
      const mine=message.senderId===me;
      const row=node('div','message-row'+(mine?' mine':''));
      row.append(node('div','bubble',message.body));
      const read=message.readAt || (readThrough && message.id<=readThrough);
      row.append(node('span','message-time',time(message.sentAt)+(mine?(read?' · Прочитано':' · Отправлено'):'')));
      list.append(row);
    }
    $('empty-thread').hidden=sorted.length>0;
  }
  async function markRead(peerId) {
    if(document.hidden || !document.querySelector('.messenger').classList.contains('thread-open'))return;
    const ids=[...shown.values()].filter(m=>m.senderId!==me).map(m=>m.id);
    if(ids.length)await api('/with/'+peerId+'/read?through='+Math.max(...ids),{method:'POST'});
  }
  async function refreshUnread() {
    const data=await api('/unread'); $('total-unread').hidden=!data.count; $('total-unread').textContent=data.count>99?'99+':data.count;
  }
  async function openThread(person) {
    if(selected)drafts.set(selected.id,$('message').value);
    selected=person; const version=++generation; shown.clear(); messageSignature='';
    $('welcome').hidden=true; ['thread-header','message-scroll','composer'].forEach(id=>$(id).hidden=false);
    $('peer-name').textContent=person.name; $('peer-role').textContent=[roles[person.role],person.city].filter(Boolean).join(' · ');
    $('peer-name').href = $('peer-name').dataset.profileUrl + encodeURIComponent(person.id);
    $('peer-avatar').textContent=nameInitial(person.name); $('message').value=drafts.get(person.id)||''; updateCounter();
    $('message-list').replaceChildren(node('p','list-note','Загружаем переписку…'));
    $('empty-thread').hidden=true; $('older').hidden=true;
    document.querySelector('.messenger').classList.add('thread-open'); renderContacts(); feedback('');
    loading=true; $('send').disabled=true;
    try {
      const data=await api('/with/'+person.id);
      if(version!==generation)return;
      for(const message of data.messages)shown.set(message.id,message);
      renderMessages(data.readThrough); $('older').hidden=data.messages.length<50;
      $('message-scroll').scrollTop=$('message-scroll').scrollHeight;
      await markRead(person.id); await refreshUnread();
      if(mode==='chats')await loadContacts();
    } catch(error){if(version===generation)feedback(error.message);}
    finally{if(version===generation){loading=false;$('send').disabled=sending;}}
  }
  async function syncThread() {
    if(!selected || loading)return;
    const version=generation, peerId=selected.id, last=Math.max(0,...shown.keys());
    const box=$('message-scroll'); const atBottom=box.scrollHeight-box.scrollTop-box.clientHeight<100;
    const data=await api('/with/'+peerId+'?after='+last);
    if(version!==generation)return;
    for(const message of data.messages)shown.set(message.id,message);
    renderMessages(data.readThrough);
    if(atBottom)box.scrollTop=box.scrollHeight;
    await markRead(peerId);
  }
  function updateCounter(){$('counter').textContent=$('message').value.length;}
  $('message').addEventListener('input',updateCounter);
  $('message').addEventListener('keydown',event=>{if(event.key==='Enter'&&!event.shiftKey&&!event.isComposing){event.preventDefault();$('composer').requestSubmit();}});
  $('composer').addEventListener('submit',async event=>{
    event.preventDefault(); if(!selected||loading||sending)return;
    const body=$('message').value;
    if(!body.trim()||body.length>2000){feedback('Введите сообщение от 1 до 2000 символов.');return;}
    sending=true; $('send').disabled=true; const peerId=selected.id, version=generation;
    try {
      await api('/with/'+peerId,{method:'POST',body:JSON.stringify({body})});
      drafts.delete(peerId);
      if(version===generation){if($('message').value===body)$('message').value='';updateCounter();feedback('');await syncThread();$('message-scroll').scrollTop=$('message-scroll').scrollHeight;}
      if(mode==='chats')await loadContacts();
    } catch(error){feedback(error.message+' Текст сохранён в поле ввода. При обрыве связи проверьте диалог перед повторной отправкой.');}
    finally{sending=false;$('send').disabled=loading;}
  });
  $('older').addEventListener('click',async()=>{
    if(!selected||loading)return;
    const version=generation, box=$('message-scroll'), oldHeight=box.scrollHeight;
    $('older').disabled=true;
    try{const data=await api('/with/'+selected.id+'?before='+Math.min(...shown.keys()));
      if(version!==generation)return;
      for(const message of data.messages)shown.set(message.id,message);
      renderMessages(data.readThrough); $('older').hidden=data.messages.length<50;
      box.scrollTop+=box.scrollHeight-oldHeight;
    }catch(error){feedback(error.message);}finally{$('older').disabled=false;}
  });
  $('tab-chats').onclick=()=>changeMode('chats'); $('tab-people').onclick=()=>changeMode('people');
  $('new-chat').onclick=$('welcome-new').onclick=()=>changeMode('people');
  $('back').onclick=()=>document.querySelector('.messenger').classList.remove('thread-open');
  $('more-contacts').onclick=async()=>{ $('more-contacts').disabled=true;try{await loadContacts(true);}catch(error){feedback(error.message);}finally{$('more-contacts').disabled=false;} };
  let searchTimer;
  $('search').oninput=()=>{clearTimeout(searchTimer);if(mode==='chats')renderContacts();else searchTimer=setTimeout(()=>loadContacts().catch(e=>feedback(e.message)),250);};
  async function poll(){if(polling||document.hidden)return;polling=true;try{await syncThread();await refreshUnread();if(mode==='chats'&&page===0)await loadContacts();}catch(error){feedback(error.message);}finally{polling=false;}}
  Promise.all([loadContacts(),refreshUnread()]).catch(e=>feedback(e.message));
  setInterval(poll,5000); document.addEventListener('visibilitychange',()=>{if(!document.hidden)poll();});
})();

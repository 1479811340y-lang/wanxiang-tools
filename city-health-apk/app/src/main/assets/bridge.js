window.exportSelected=function(){
 const ids=[...document.querySelectorAll('.sel:checked')].map(x=>x.value);
 if(!ids.length){alert('请先勾选要导出的记录');return;}
 const selected=records.filter(r=>ids.includes(r.id));
 const escHtml=s=>String(s??'').replace(/[&<>"]/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;'}[c]));
 const pages=selected.map((r,index)=>{
   const doc=new DOMParser().parseFromString('<div id="root">'+r.html+'</div>','text/html');
   const root=doc.getElementById('root');
   root.querySelectorAll('input[type="checkbox"]').forEach(x=>{
     const mark=doc.createElement('span');
     mark.textContent=x.checked||x.hasAttribute('checked')?'☑':'☐';
     mark.style.cssText='font-family:Arial,sans-serif;font-size:11pt;margin-right:2pt;';
     x.replaceWith(mark);
   });
   root.querySelectorAll('input:not([type="checkbox"]),textarea,select').forEach(x=>{
     const v=doc.createElement('span');
     v.textContent=x.value||x.getAttribute('value')||'';
     x.replaceWith(v);
   });
   root.querySelectorAll('button,.actions,.tabs,.recbox,.meta').forEach(x=>x.remove());
   root.querySelectorAll('[contenteditable]').forEach(x=>x.removeAttribute('contenteditable'));
   root.querySelectorAll('.panel').forEach(x=>{x.style.display='block';x.style.boxShadow='none';});
   return (index?'<br clear="all" style="page-break-before:always;mso-break-type:section-break;">':'')+
     '<div class="record-page"><h2 class="record-title">'+escHtml(r.name)+'（'+(r.type==='housing'?'住宅小区调查表':'社区调查表')+'）</h2>'+root.innerHTML+'</div>';
 }).join('');
 const css=document.querySelector('style')?.innerHTML||'';
 const html='<!DOCTYPE html><html xmlns:o="urn:schemas-microsoft-com:office:office" xmlns:w="urn:schemas-microsoft-com:office:word" xmlns="http://www.w3.org/TR/REC-html40"><head><meta charset="utf-8"><meta name="ProgId" content="Word.Document"><meta name="Generator" content="Microsoft Word"><title>涟水县2027年度城市体检调查记录</title><!--[if gte mso 9]><xml><w:WordDocument><w:View>Print</w:View><w:DoNotOptimizeForBrowser/></w:WordDocument></xml><![endif]--><style>'+css+
   '\n@page Section1{size:595.3pt 841.9pt;margin:30pt 28pt 30pt 28pt;mso-page-orientation:portrait;}div.Section1{page:Section1;}body{background:#fff;color:#000;font-family:"宋体","SimSun",serif;font-size:10pt;} .record-page{page-break-after:always;} .record-title{text-align:center;font-family:"黑体","SimHei",sans-serif;font-size:16pt;font-weight:bold;margin:0 0 10pt 0;} .source-table{border-collapse:collapse;width:100%;table-layout:fixed;margin:0 0 8pt 0;font-size:9pt;page-break-inside:auto;} .source-table tr{page-break-inside:avoid;} .source-table td,.source-table th{border:1px solid #555;padding:4pt 3pt;vertical-align:middle;word-wrap:break-word;} .source-table .section,.source-table th{background:#eee;text-align:center;font-weight:bold;} .fill{min-height:16pt;border-bottom:1px solid #888;} .opt{display:inline;} @media print{.top,.recbox,.meta{display:none!important;}} </style></head><body><div class="Section1">'+pages+'</div></body></html>';
 AndroidBridge.saveFile('涟水县2027年度城市体检调查记录_正式Word版.doc',btoa(unescape(encodeURIComponent(html))));
};
window.backup=function(){AndroidBridge.saveFile('城市体检调查数据备份.json',btoa(unescape(encodeURIComponent(JSON.stringify(records,null,2)))));};
window.restoreBackup=function(){AndroidBridge.pickBackup();};
window.onBackupPicked=function(b){
 try{const x=JSON.parse(decodeURIComponent(escape(atob(b))));if(!Array.isArray(x))throw 0;
 if(confirm('恢复备份将覆盖当前设备已保存的记录，确定继续？')){records=x;localStorage.setItem(STORE,JSON.stringify(records));renderRecords();alert('恢复完成');}}
 catch(e){alert('备份文件格式不正确');}
};

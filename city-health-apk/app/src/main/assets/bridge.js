window.exportSelected=function(){
 const ids=[...document.querySelectorAll('.sel:checked')].map(x=>x.value);
 if(!ids.length){alert('请先勾选要导出的记录');return;}
 const selected=records.filter(r=>ids.includes(r.id));
 const body=selected.map(r=>'<h2>'+esc(r.name)+' - '+(r.type==='housing'?'住宅小区调查表':'社区调查表')+'</h2><div>'+r.html+'</div>').join('<div style="page-break-before:always"></div>');
 const css=document.querySelector('style').innerHTML;
 const html='<!doctype html><html><head><meta charset="utf-8"><style>'+css+'body{background:white}.meta{display:none}.panel{display:block!important}.source-table{font-size:10pt}</style></head><body>'+body+'</body></html>';
 AndroidBridge.saveFile('涟水县2027年度城市体检调查记录_合并导出.doc',btoa(unescape(encodeURIComponent(html))));
};
window.backup=function(){AndroidBridge.saveFile('城市体检调查数据备份.json',btoa(unescape(encodeURIComponent(JSON.stringify(records,null,2)))));};
window.restoreBackup=function(){AndroidBridge.pickBackup();};
window.onBackupPicked=function(b){
 try{const x=JSON.parse(decodeURIComponent(escape(atob(b))));if(!Array.isArray(x))throw 0;
 if(confirm('恢复备份将覆盖当前设备已保存的记录，确定继续？')){records=x;localStorage.setItem(STORE,JSON.stringify(records));renderRecords();alert('恢复完成');}}
 catch(e){alert('备份文件格式不正确');}
};

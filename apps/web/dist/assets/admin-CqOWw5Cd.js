import"./main-CcGJrpld.js";import{CONFIG as m}from"./config-CUsExwYE.js";import{getFirebaseAuth as A,getCurrentIdToken as M}from"./firebase-BZdkdy7B.js";const T=document.querySelectorAll(".tab-btn"),C=document.querySelectorAll('[id^="tab-"]');T.forEach(e=>{e.addEventListener("click",()=>{const s=e.dataset.tab;T.forEach(t=>{t.setAttribute("aria-selected",t===e),t.classList.toggle("bg-[color-mix(in_srgb,var(--accent)_12%,transparent)] text-[var(--accent)]",t===e),t.classList.toggle("text-[var(--fg-muted)]",t!==e)}),C.forEach(t=>{t.classList.toggle("hidden",t.id!==`tab-${s}`)}),s==="users"?f(1):s==="matches"?U(1):s==="reports"&&N(1)})});async function j(){var e;try{const s=A();if(!(s!=null&&s.currentUser))return window.location.href="/src/pages/login.html",null;const t=await M(),o=await fetch(`${m.apiBaseUrl}/users/profile`,{headers:{Authorization:`Bearer ${t}`},credentials:"include"});if(!o.ok)throw new Error("Not authorized");return(e=(await o.json()).profile)!=null&&e.is_admin?t:(window.location.href="/src/pages/dashboard.html",null)}catch{return window.location.href="/src/pages/login.html",null}}async function u(){const e=A();return e!=null&&e.currentUser?M():null}async function R(){var e,s,t,o,a,i,d;try{const n=await u();if(!n)throw new Error("Not signed in");const c=await fetch(`${m.apiBaseUrl}/admin/stats`,{headers:{Authorization:`Bearer ${n}`},credentials:"include"});if(!c.ok)throw new Error("Failed to load stats");const{stats:r}=await c.json();document.getElementById("statUsers").textContent=((e=r.totalUsers)==null?void 0:e.toLocaleString())||"—",document.getElementById("statMatches").textContent=((s=r.totalMatches)==null?void 0:s.toLocaleString())||"—",document.getElementById("statActive").textContent=((t=r.activeUsersToday)==null?void 0:t.toLocaleString())||"—",document.getElementById("statAvgElo").textContent=((o=r.avgElo)==null?void 0:o.toLocaleString())||"—",document.getElementById("statTotalReps").textContent=((a=r.totalReps)==null?void 0:a.toLocaleString())||"—",document.getElementById("statSignups").textContent=((d=(i=r.recentSignups)==null?void 0:i.reduce((p,l)=>p+l._count,0))==null?void 0:d.toLocaleString())||"—"}catch(n){console.error("Failed to load stats:",n)}}let v=1,B=1;async function f(e=1){var o;v=e;const s=((o=document.getElementById("userSearch"))==null?void 0:o.value)||"",t=document.getElementById("usersTable");t.innerHTML='<tr><td colspan="5" class="p-8 text-center text-[var(--fg-muted)]">Loading...</td></tr>';try{const a=await u();if(!a)throw new Error("Not signed in");const i=await fetch(`${m.apiBaseUrl}/admin/users?page=${e}&limit=20&search=${encodeURIComponent(s)}`,{headers:{Authorization:`Bearer ${a}`},credentials:"include"});if(!i.ok)throw new Error("Failed to load users");const{users:d,pagination:n}=await i.json();B=n.pages;const c=document.getElementById("usersTable");d.length===0?c.innerHTML='<tr><td colspan="5" class="p-8 text-center text-[var(--fg-muted)]">No users found</td></tr>':(c.innerHTML=d.map(r=>{var p,l,g,b,x,w,$,y,E,k;return`
        <tr class="border-b border-[var(--border)]/50 hover:bg-[var(--bg-subtle)]">
          <td class="p-4">
            <div class="flex items-center gap-3">
              <div class="h-9 w-9 rounded-full bg-[color-mix(in_srgb,var(--accent)_15%,transparent)] flex items-center justify-center text-[var(--accent)] font-bold text-sm">
                ${((l=(p=r.profile)==null?void 0:p.username)==null?void 0:l.charAt(0).toUpperCase())||"?"}
              </div>
              <div>
                <p class="font-semibold text-[var(--fg)]">@${((g=r.profile)==null?void 0:g.username)||"No profile"}</p>
                <p class="font-mono-num text-xs text-[var(--fg-muted)]">${r.email}</p>
              </div>
            </div>
          </td>
          <td class="p-4">
            <div class="flex items-center gap-4 text-sm text-[var(--fg-muted)]">
              <span class="font-mono-num tabular-nums text-[var(--accent)]">${((b=r.profile)==null?void 0:b.elo)||0} ELO</span>
              <span>${((x=r.profile)==null?void 0:x.total_matches)||0} matches</span>
              <span>${((w=r.profile)==null?void 0:w.wins)||0}W / ${(($=r.profile)==null?void 0:$.losses)||0}L</span>
              <span>${((y=r.profile)==null?void 0:y.total_reps)||0} reps</span>
            </div>
          </td>
          <td class="p-4">
            <span class="badge badge-${r.provider==="GOOGLE"?"success":r.provider==="SUPABASE"?"primary":"ghost"} text-xs">${r.provider}</span>
          </td>
          <td class="p-4 font-mono-num text-sm text-[var(--fg-muted)]">
            ${new Date(r.created_at).toLocaleDateString()}
          </td>
          <td class="p-4 text-right">
            ${(E=r.profile)!=null&&E.is_admin?'<span class="badge badge-primary text-xs">ADMIN</span>':`
              <button onclick="banUser('${r.id}', '${((k=r.profile)==null?void 0:k.username)||"User"}')" class="flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-[var(--error)]/10 text-[var(--error)] text-xs font-medium hover:bg-[var(--error)]/20 transition-colors">
                <svg class="h-3.5 w-3.5" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M5 13l4 4L19 7"/></svg>
                Ban
              </button>
            `}
          </td>
        </tr>
      `}).join(""),_("usersPagination",v,B,f))}catch(a){console.error("Failed to load users:",a),document.getElementById("usersTable").innerHTML='<tr><td colspan="5" class="p-8 text-center text-[var(--error)]">Failed to load users</td></tr>'}}let L=1,I=1;async function U(e=1){L=e;const s=document.getElementById("matchesTable");s.innerHTML='<tr><td colspan="6" class="p-8 text-center text-[var(--fg-muted)]">Loading...</td></tr>';try{const t=await u();if(!t)throw new Error("Not signed in");const o=await fetch(`${m.apiBaseUrl}/admin/matches?page=${e}&limit=20`,{headers:{Authorization:`Bearer ${t}`},credentials:"include"});if(!o.ok)throw new Error("Failed to load matches");const{matches:a,pagination:i}=await o.json();I=i.pages;const d=document.getElementById("matchesTable");a.length===0?d.innerHTML='<tr><td colspan="6" class="p-8 text-center text-[var(--fg-muted)]">No matches found</td></tr>':(d.innerHTML=a.map(n=>{var c,r;return`
        <tr class="border-b border-[var(--border)]/50 hover:bg-[var(--bg-subtle)]">
          <td class="p-4 font-mono-num text-sm text-[var(--accent)]">${n.room_code}</td>
          <td class="p-4">
            <div class="flex flex-col gap-1">
              ${n.participants.map(p=>{var l,g;return`<span class="text-sm text-[var(--fg)]">@${((g=(l=p.user)==null?void 0:l.profile)==null?void 0:g.username)||"Unknown"}</span>`}).join("")}
            </div>
          </td>
          <td class="p-4 font-mono-num text-sm">
            ${n.result?n.result.is_draw?"DRAW":`${((c=n.participants[0])==null?void 0:c.verified_reps)||0} - ${((r=n.participants[1])==null?void 0:r.verified_reps)||0}`:"—"}
          </td>
          <td class="p-4">
            <span class="badge badge-${n.status==="COMPLETED"?"success":n.status==="ACTIVE"?"primary":n.status==="WAITING"?"ghost":n.status==="FORFEITED"?"warning":"secondary"}">${n.status}</span>
          </td>
          <td class="p-4 font-mono-num text-sm text-[var(--fg-muted)]">${Math.floor(n.duration_seconds/60)}:${String(n.duration_seconds%60).padStart(2,"0")}</td>
          <td class="p-4 font-mono-num text-sm text-[var(--fg-muted)]">${new Date(n.created_at).toLocaleString()}</td>
        </tr>
      `}).join(""),_("matchesPagination",L,I,U))}catch(t){console.error("Failed to load matches:",t),document.getElementById("matchesTable").innerHTML='<tr><td colspan="6" class="p-8 text-center text-[var(--error)]">Failed to load matches</td></tr>'}}let F=1,H=1;async function N(e=1){F=e;const s=document.getElementById("reportsList");s.innerHTML='<div class="p-8 text-center text-[var(--fg-muted)]">Loading...</div>';try{const t=await u();if(!t)throw new Error("Not signed in");const o=await fetch(`${m.apiBaseUrl}/admin/reports?page=${e}&limit=20`,{headers:{Authorization:`Bearer ${t}`},credentials:"include"});if(!o.ok)throw new Error("Failed to load reports");const{reports:a,pagination:i}=await o.json();H=i.pages;const d=document.getElementById("reportsList");a.length===0?d.innerHTML='<div class="p-8 text-center text-[var(--fg-muted)]">No reports found</div>':d.innerHTML=a.map(n=>{var c,r,p,l;return`
        <div class="p-4 hover:bg-[var(--bg-subtle)]">
          <div class="flex flex-col sm:flex-row sm:items-center sm:justify-between gap-3 mb-2">
            <div class="flex items-center gap-3">
              <span class="badge badge-warning">${n.reason}</span>
              <span class="font-mono-num text-xs text-[var(--fg-muted)]">${new Date(n.created_at).toLocaleString()}</span>
            </div>
            <div class="flex items-center gap-2">
              <button onclick="resolveReport('${n.id}', 'DISMISS')" class="btn btn-outline btn-sm" disabled>Dismiss</button>
              <button onclick="resolveReport('${n.id}', 'WARN')" class="btn btn-outline btn-sm" disabled>Warn</button>
              <button onclick="resolveReport('${n.id}', 'BAN')" class="btn btn-secondary btn-sm" disabled>Ban User</button>
            </div>
          </div>
          <div class="grid grid-cols-2 gap-4 text-sm">
            <div>
              <p class="font-mono-num text-xs uppercase tracking-wider text-[var(--fg-muted)]">Reporter</p>
              <p class="font-semibold text-[var(--fg)]">@${((r=(c=n.reporter)==null?void 0:c.profile)==null?void 0:r.username)||"Unknown"}</p>
            </div>
            <div>
              <p class="font-mono-num text-xs uppercase tracking-wider text-[var(--fg-muted)]">Reported</p>
              <p class="font-semibold text-[var(--fg)]">@${((l=(p=n.reported)==null?void 0:p.profile)==null?void 0:l.username)||"Unknown"}</p>
            </div>
            <div class="sm:col-span-2">
              <p class="font-mono-num text-xs uppercase tracking-wider text-[var(--fg-muted)]">Details</p>
              <p class="text-[var(--fg)]">${n.details||"No details provided"}</p>
            </div>
            ${n.match?`
            <div>
              <p class="font-mono-num text-xs uppercase tracking-wider text-[var(--fg-muted)]">Match</p>
              <p class="font-mono-num text-[var(--accent)]">${n.match.room_code}</p>
            </div>
            `:""}
          </div>
        </div>
      `}).join("")}catch(t){console.error("Failed to load reports:",t),document.getElementById("reportsList").innerHTML='<div class="p-8 text-center text-[var(--error)]">Failed to load reports</div>'}}async function D(e,s){if(confirm(`Ban user "${s}"?`))try{const t=await u();if(!t)throw new Error("Not signed in");if(!(await fetch(`${m.apiBaseUrl}/admin/users/${e}/ban`,{method:"POST",headers:{Authorization:`Bearer ${t}`,"Content-Type":"application/json"},credentials:"include",body:JSON.stringify({reason:"Admin action"})})).ok)throw new Error("Failed to ban user");alert("User banned"),f(v)}catch{alert("Failed to ban user")}}async function O(e,s){try{const t=await u();if(!t)throw new Error("Not signed in");if(!(await fetch(`${m.apiBaseUrl}/admin/reports/${e}/resolve`,{method:"POST",headers:{Authorization:`Bearer ${t}`,"Content-Type":"application/json"},credentials:"include",body:JSON.stringify({action:s})})).ok)throw new Error("Failed to resolve report");alert(`Report ${s.toLowerCase()}ed`),N(F)}catch{alert("Failed to resolve report")}}function _(e,s,t,o){const a=document.getElementById(e);if(a){if(t<=1){a.innerHTML="";return}a.innerHTML=`
    <button class="btn btn-outline btn-sm" data-page="${s-1}" ${s===1?"disabled":""}><svg class="h-4 w-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M15 19l-7-7 7-7"/></svg></button>
    <span class="font-mono-num text-sm text-[var(--fg-muted)]">Page ${s} of ${t}</span>
    <button class="btn btn-outline btn-sm" data-page="${s+1}" ${s===t?"disabled":""}><svg class="h-4 w-4" fill="none" stroke="currentColor" viewBox="0 0 24 24"><path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M9 5l7 7-7 7"/></svg></button>
  `,a.querySelectorAll("button[data-page]").forEach(i=>{i.addEventListener("click",()=>o(parseInt(i.dataset.page,10)))})}}window.banUser=D;window.resolveReport=O;const h=document.getElementById("userSearch");h&&h.addEventListener("input",()=>{clearTimeout(h.timeout),h.timeout=setTimeout(()=>f(1),300)});const P=localStorage.getItem("theme")||"light";document.documentElement.setAttribute("data-theme",P);const S=document.getElementById("themeToggle");S&&S.addEventListener("click",()=>{const e=document.documentElement.getAttribute("data-theme")==="dark";document.documentElement.setAttribute("data-theme",e?"light":"dark"),localStorage.setItem("theme",e?"light":"dark")});async function z(){await j()&&(await R(),f(1))}z();
//# sourceMappingURL=admin-CqOWw5Cd.js.map

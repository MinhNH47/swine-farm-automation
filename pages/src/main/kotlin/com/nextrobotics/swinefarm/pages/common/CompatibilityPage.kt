package com.nextrobotics.swinefarm.pages.common

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.nextrobotics.swinefarm.core.base.BasePage
import java.util.Base64

class CompatibilityPage : BasePage() {
    private fun button(name: String) = page.getByRole(AriaRole.BUTTON,
        Page.GetByRoleOptions().setName(name).setExact(true)).first()

    fun press(name: String, touch: Boolean = false) {
        if (touch) button(name).tap() else button(name).click()
    }

    fun browserInfo(): String {
        val browser = checkNotNull(page.context().browser())
        return "${browser.browserType().name()} ${browser.version()}"
    }

    fun mainBlocks() = page.evaluate("""() => {
        const nodes=[...document.querySelectorAll("h2,h3,section,table,.grid,canvas,video")];
        return nodes.some(e=>e.offsetWidth && e.offsetHeight && !e.closest("nav,header,aside"));
    }""") == true

    fun dimensions() = page.evaluate("() => innerWidth+'x'+innerHeight") as String
    fun tokenAbsent() = page.evaluate("() => localStorage.getItem('cpf_token') === null") == true

    fun settled() = page.evaluate("""() => new Promise(resolve =>
        requestAnimationFrame(() => requestAnimationFrame(() =>
          resolve(!document.querySelector('[aria-busy=true], [role=progressbar][aria-valuetext=Loading]')))))""") == true

    fun sectionsFit(wide: Boolean, ai: Boolean) = page.evaluate("""([wide, ai]) => {
        const visible = e => e.offsetWidth && e.offsetHeight && !e.closest('nav,aside,header');
        const all = s => Array.from(document.querySelectorAll(s)).filter(visible);
        const rect = e => e.getBoundingClientRect();
        const groups = all('.grid').map(g => [...g.children].filter(visible)).filter(g => g.length>1);
        const rows = groups.map(g => g.map(rect));
        const overlap = (a,b) => Math.min(a.right,b.right)>Math.max(a.left,b.left)+1 &&
            Math.min(a.bottom,b.bottom)>Math.max(a.top,b.top)+1;
        if(rows.some(row=>row.some((a,i)=>row.slice(i+1).some(b=>overlap(a,b))))) return false;
        if(!wide) return true;
        if(ai && !rows.some(row=>row.length===2 && Math.abs(row[0].top-row[1].top)<2 &&
            row[0].right<=row[1].left+1)) return false;
        const cards = groups.filter(g=>g.length>=3 && g.some(e=>e.querySelector('h2,h3')));
        return cards.every(g=>g.every(e=>Math.abs(rect(e).width-rect(g[0]).width)<2)) &&
            all('table').every(t=>rect(t).width>=t.parentElement.clientWidth-2);
    }""", listOf(wide, ai)) == true

    fun controlsClear() = page.evaluate("""() => {
        const nodes = [...document.querySelectorAll('button,h1,h2,h3,label,p,[role=tab]')];
        return nodes.filter(e=>e.offsetWidth && e.offsetHeight && !e.closest('nav,aside,table,[hidden]')).every(e=>{
            const r=e.getBoundingClientRect();
            if(r.bottom<=0 || r.top>=innerHeight) return true;
            if(r.left < -1 || r.right>innerWidth+1 || e.scrollWidth>e.clientWidth+1 ||
               e.scrollHeight>e.clientHeight+1) return false;
            const x=r.left+r.width/2,y=r.top+r.height/2;
            if(y<0 || y>=innerHeight || getComputedStyle(e).pointerEvents==='none') return true;
            const hit=document.elementFromPoint(x,y);
            return !!hit && (hit.contains(e)||e.contains(hit));
        });
    }""") == true

    fun scrollTable() = page.locator("table:visible").first().evaluate("""t => {
        const x=scrollX;
        for(let p=t.parentElement;p && p!==document.body;p=p.parentElement){
            if(!/auto|scroll/.test(getComputedStyle(p).overflowX)) continue;
            const old=p.scrollLeft;
            p.scrollLeft=p.scrollWidth;
            const moved=p.scrollLeft>old && scrollX===x;
            p.scrollLeft=old;
            if(moved) return true;
        }
        return false;
    }""") == true

    fun selectPpe(label: String): Boolean {
        val option = page.locator("select:visible option").filter(Locator.FilterOptions().setHasText(label)).first()
        if (!waitUntil { option.count() > 0 }) return false
        val title = option.textContent().orEmpty()
        if (!title.contains("Online", true)) return false
        option.locator("..").selectOption(com.microsoft.playwright.options.SelectOption().setLabel(title))
        return true
    }

    private fun dialog() = page.locator("[role=dialog]:visible, div.fixed.inset-0:visible").last()
    fun dialogVisible() = dialog().isVisible
    fun dialogFits() = dialog().evaluate(FITS) == true
    fun scrollDialog() = dialog().evaluate("""d => [d,...d.querySelectorAll('*')].some(e=>{
        if(!/auto|scroll/.test(getComputedStyle(e).overflowY) || e.scrollHeight<=e.clientHeight) return false;
        e.scrollTop=e.scrollHeight;
        return e.scrollTop>0 && e.scrollTop+e.clientHeight>=e.scrollHeight-1;
    })""") == true

    fun footerAvailable(labels: List<String>) = labels.all { name ->
        val control = dialog().getByRole(AriaRole.BUTTON, Locator.GetByRoleOptions().setName(name).setExact(true))
        control.isVisible && control.isEnabled && control.evaluate(REACHABLE) == true
    }

    // Decode in an isolated blank tab. Never pass the file or its URL to the application.
    fun decodes(file: DownloadedFile, video: Boolean): Boolean {
        val tab = page.context().newPage()
        try {
            val data = Base64.getEncoder().encodeToString(file.bytes)
            return tab.evaluate("""async ([data,video])=>{
                const bytes=Uint8Array.from(atob(data),c=>c.charCodeAt(0));
                const url=URL.createObjectURL(new Blob([bytes]));
                const m=document.createElement(video?'video':'img');
                m.muted=true;
                try {
                    m.src=url;
                    if(!video){await m.decode();return m.naturalWidth>0}
                    return await Promise.race([
                        new Promise(r=>setTimeout(()=>r(false),10000)),
                        m.play().then(()=>new Promise(r=>m.ontimeupdate=()=>r(m.videoWidth>0 && m.currentTime>0)))
                    ]);
                }catch{return false}finally{URL.revokeObjectURL(url)}
            }""", listOf(data, video)) == true
        } finally {
            tab.close()
        }
    }

    companion object {
        const val FITS = """e=>{const r=e.getBoundingClientRect();return r.left>=0 && r.top>=0 &&
            r.bottom<=innerHeight && r.right<=innerWidth && r.width>0 && r.height>0}"""
        const val REACHABLE = """e=>{const r=e.getBoundingClientRect();return ($FITS)(e) &&
            e.contains(document.elementFromPoint(r.left+r.width/2,r.top+r.height/2))}"""
    }
}

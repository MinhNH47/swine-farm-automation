package com.nextrobotics.swinefarm.pages.common

import com.microsoft.playwright.Locator
import com.microsoft.playwright.Page
import com.microsoft.playwright.options.AriaRole
import com.nextrobotics.swinefarm.core.base.BasePage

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

    fun summaryVisible() = page.locator("h2:visible, .grid > div:visible > p.text-2xl").count() >= 3
    fun tableVisible() = page.getByRole(AriaRole.TABLE).first().isVisible
    fun tabsPresent(vararg labels: String) = labels.all { button(it).isVisible }

    fun dimensions() = page.evaluate("() => innerWidth+'x'+innerHeight") as String
    fun tokenAbsent() = page.evaluate("() => localStorage.getItem('cpf_token') === null") == true

    fun settled() = page.evaluate("""() => new Promise(resolve =>
        requestAnimationFrame(() => requestAnimationFrame(() =>
          resolve(!document.querySelector('[aria-busy=true], [role=progressbar][aria-valuetext=Loading]')))))""") == true

    fun sectionsFit(wide: Boolean, ai: Boolean, metrics: Boolean = false, table: Boolean = false) =
        page.evaluate("""([wide, ai, metrics, table]) => {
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
        const cards = groups.filter(g=>g.length>=3 && g.some(e=>e.querySelector('h2,.text-2xl')));
        if(metrics && !cards.length || table && !all('table').length) return false;
        return cards.every(g=>g.every(e=>Math.abs(rect(e).width-rect(g[0]).width)<2 &&
            Math.abs(rect(e).top-rect(g[0]).top)<2)) &&
            all('table').every(t=>rect(t).width>=t.parentElement.clientWidth-2);
    }""", listOf(wide, ai, metrics, table)) == true

    fun scrollAndCheckControls() = page.evaluate("""async () => {
        const title = [...document.querySelectorAll('h1')].find(e=>e.offsetWidth && !e.closest('nav,aside'));
        if(!title) return false;
        let sc=title.parentElement;
        while(sc && sc!==document.body && !(sc.scrollHeight>sc.clientHeight &&
              /auto|scroll/.test(getComputedStyle(sc).overflowY))) sc=sc.parentElement;
        if(!sc || sc===document.body) sc=document.scrollingElement;
        const clear = () => {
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
        };
        sc.scrollTop=0;
        for(let i=0;i<200;i++){
            await new Promise(resolve=>requestAnimationFrame(()=>requestAnimationFrame(()=>resolve())));
            if(!clear() || document.documentElement.scrollWidth>innerWidth) return false;
            if(sc.scrollTop+sc.clientHeight>=sc.scrollHeight-1) return true;
            sc.scrollTop+=Math.max(1,Math.floor(sc.clientHeight*0.7));
        }
        return false;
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

    fun selectPpe(zone: String, camera: String): Boolean {
        // PPE-CHECK-06 chỉ liệt kê camera Online theo khu vực, tên dạng <tên> (<mã>).
        for (label in listOf(zone, camera)) {
            val option = page.getByRole(AriaRole.OPTION, Page.GetByRoleOptions().setName(label)
                .setExact(true).setIncludeHidden(true))
            if (!waitUntil { option.count() == 1 }) return false
            option.locator("..").selectOption(com.microsoft.playwright.options.SelectOption().setLabel(label))
        }
        return true
    }

    private fun dialog(): Locator {
        val panel = page.locator("[role=dialog]:visible").last()
        if (panel.isVisible) return panel
        return page.locator("div.fixed.inset-0:visible > :is(div,section):visible")
            .filter(Locator.FilterOptions().setHas(page.locator("button"))).last()
    }

    fun closeDialog() = dialog().getByRole(AriaRole.BUTTON,
        Locator.GetByRoleOptions().setName("Close").setExact(true)).click()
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

    fun openConfirmation(steps: List<String>) {
        steps.forEach { press(it) }
    }

    fun formValues(selector: String) = page.locator(selector).all().filter { it.isVisible }.map {
        it.evaluate("e => (e.value ?? e.innerText).trim()") as String
    }

    fun signatureImages(selector: String): List<ByteArray> =
        page.locator(selector).all().filter { it.isVisible }.map { element ->
            val png = element.evaluate("""e=>{
                const c=document.createElement('canvas');
                c.width=e.naturalWidth||e.width; c.height=e.naturalHeight||e.height;
                if(!c.width||!c.height) return '';
                try {
                    c.getContext('2d').drawImage(e,0,0);
                    return c.toDataURL().split(',')[1] || '';
                } catch { return ''; }
            }""") as String
            java.util.Base64.getDecoder().decode(png)
        }

    fun exportConfirmation(label: String) = collectDownloads { press(label) }

    companion object {
        const val FITS = """e=>{const r=e.getBoundingClientRect();return r.left>=0 && r.top>=0 &&
            r.bottom<=innerHeight && r.right<=innerWidth && r.width>0 && r.height>0}"""
        const val REACHABLE = """e=>{const r=e.getBoundingClientRect();return ($FITS)(e) &&
            e.contains(document.elementFromPoint(r.left+r.width/2,r.top+r.height/2))}"""
    }
}

package com.nextrobotics.swinefarm.tests.support

import com.nextrobotics.swinefarm.core.config.*
import com.nextrobotics.swinefarm.core.config.DeviceProfile.Engine
import com.nextrobotics.swinefarm.pages.common.NavBarPage
import com.nextrobotics.swinefarm.tests.compat.Compatibility
import com.nextrobotics.swinefarm.tests.compat.CompatibilityTest
import com.nextrobotics.swinefarm.tests.compat.Product
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.opentest4j.TestAbortedException
import java.nio.file.Path

class CompatibilityConfigTest {
    @Test
    fun matrix() {
        val all = Compatibility.matrix
        assertEquals(7, all.size)
        assertEquals(7, all.toSet().size)
        for (os in listOf(10, 11)) for (product in Product.entries) {
            val name = "WIN${os}_$product"
            if (os == 11 && product == Product.CHROME) {
                assertThrows<TestAbortedException> { Compatibility.select(name, false) }
                continue
            }
            val entry = Compatibility(os, product)
            if (product in setOf(Product.FIREFOX, Product.COCCOC)) {
                assertThrows<TestAbortedException> { Compatibility.select(name, false) }
            } else assertEquals(entry, Compatibility.select(name, false))
            val target = entry.target(Path.of("example.exe"))
            val options = BrowserConfig.launchOptions(DeviceProfile.DESKTOP, target)
            assertEquals(if (product == Product.FIREFOX) Engine.FIREFOX else Engine.CHROMIUM, target.engine)
            assertEquals(mapOf(Product.EDGE to "msedge", Product.CHROME to "chrome")[product], options.channel)
            assertEquals(product == Product.COCCOC, options.executablePath != null)
        }
        assertThrows<IllegalArgumentException> { BrowserTarget(Engine.CHROMIUM, "chrome", Path.of("example.exe")) }
        assertThrows<TestAbortedException> { Compatibility.select("WIN10_EDGE", true) }
        assertThrows<TestAbortedException> { Compatibility.select("WIN12_FIREFOX", false) }
        assertEquals(Product.CHROME, Compatibility.select("WIN11_CHROME", true).product)
    }

    @Test
    fun profiles() {
        val desktop = DeviceProfile.DESKTOP
        assertEquals(EnvConfig.browserChannel, BrowserConfig.launchOptions(desktop).channel)
        assertEquals(EnvConfig.browserChannel, BrowserConfig.persistentContextOptions(desktop).channel)
        for ((tag, engine) in mapOf("Android" to Engine.CHROMIUM, "iOS" to Engine.WEBKIT)) {
            val profile = DeviceProfile.fromTags(listOf(tag))
            assertEquals(engine, profile.engine)
            assertTrue(profile.isMobile && profile.hasTouch)
            assertEquals(390 to 844, profile.viewport)
            assertNull(BrowserConfig.launchOptions(profile, BrowserTarget(engine)).channel)
        }
    }

    @Test
    fun navigation() {
        assertEquals("CP Swine Farm System", CompatibilityTest.titles[0])
        assertEquals("AI Event Inbox", CompatibilityTest.titles[1])
        val routes = CompatibilityTest.routes
        assertEquals(12, routes.size)
        assertEquals(12, routes.distinct().size)
        assertEquals(NavBarPage.ADMIN_MENU_COUNT, routes.size)
        assertEquals(NavBarPage.MENU_VI.size, routes.size)
        val paths = NavBarPage.MENU_EN.zip(routes).toMap()
        NavBarPage.KNOWN_PATHS.forEach { (menu, path) -> assertEquals(path, paths[menu]) }
        assertEquals("/edge-devices", paths["Edge Devices"])
        for (name in NavBarPage.MENU_EN.drop(7))
            assertEquals("/applications/" + name.lowercase().replace(' ', '-'), paths[name])
    }
}

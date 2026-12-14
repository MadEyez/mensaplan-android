package org.mensaplan.app

import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.*
import org.junit.Test

class SessionsTest {
    @Test fun guestNamesAreScopedToTheAuthenticatedAccount() {
        MockWebServer().use { mock ->
            val sessions = Sessions { Portal(mock.url("/").toString()) }
            fun login(id: String, guest: String) {
                mock.enqueue(MockResponse().setBody("""{"token":"test","tgFirstname":$guest,"cpFirstname":"Other"}"""))
                sessions.register(id, sessions.authenticate(id, "test"))
            }
            login("1", "\" Alex \"")
            login("2", "\"Robin\"")
            assertEquals("Alex", sessions.displayName("1", ""))
            assertEquals("Robin", sessions.displayName("2", ""))
            assertEquals("Alias", sessions.displayName("1", "Alias"))
            login("1", "null")
            assertEquals("", sessions.displayName("1", ""))
            sessions.remove("2")
            assertEquals("", sessions.displayName("2", ""))
        }
    }

    @Test fun restoreAndRenewOnlyOnReads() {
        MockWebServer().use { mock ->
            val sessions = Sessions { Portal(mock.url("/").toString()) }
            sessions.restore("Anna")
            fun auth() = mock.enqueue(MockResponse().setBody("""{"token":"new"}"""))
            fun plan() = mock.enqueue(MockResponse().setBody("""{"orderPlaceholder":[]}"""))
            auth()
            plan()
            sessions.read("Anna", monday(today())) { "test" }
            assertEquals("/auth", mock.takeRequest().path)
            assertEquals("Bearer new", mock.takeRequest().getHeader("Authorization"))
            mock.enqueue(MockResponse().setResponseCode(401))
            auth()
            plan()
            sessions.read("Anna", monday(today())) { "test" }
            assertEquals("GET", mock.takeRequest().method)
            assertEquals("/auth", mock.takeRequest().path)
            assertEquals("GET", mock.takeRequest().method)
            mock.enqueue(MockResponse().setResponseCode(401))
            mock.enqueue(MockResponse().setResponseCode(401))
            assertThrows(LoginRequired::class.java) { sessions.read("Anna", monday(today())) { "test" } }
            assertEquals(7, mock.requestCount)
        }
    }

    @Test fun independentSessions() {
        MockWebServer().use { mock ->
            val sessions = Sessions { Portal(mock.url("/").toString()) }
            for (name in listOf("Anna", "Ben")) {
                mock.enqueue(MockResponse().setBody("""{"token":"test-$name"}"""))
                sessions.register(name, sessions.authenticate(name, "example"))
                mock.takeRequest()
            }
            assertNotEquals(accountId("Anna"), accountId("Ben"))
            assertEquals(accountId("Anna"), accountId(" Anna "))
            mock.enqueue(MockResponse().setResponseCode(401))
            assertThrows(LoginRequired::class.java) { sessions.authenticate("Ben", "wrong") }
            mock.takeRequest()
            for (name in listOf("Ben", "Anna", "Ben")) {
                mock.enqueue(MockResponse().setBody("""{"orderPlaceholder":[]}"""))
                sessions.client(name).read(monday(today()))
                assertEquals("Bearer test-" + name, mock.takeRequest().getHeader("Authorization"))
            }
            val old = sessions.client("Ben")
            sessions.remove("Ben")
            assertThrows(LoginRequired::class.java) { old.read(monday(today())) }
            assertEquals(listOf("Anna"), sessions.users)
            sessions.clear()
            assertTrue(sessions.users.isEmpty())
        }
    }
}

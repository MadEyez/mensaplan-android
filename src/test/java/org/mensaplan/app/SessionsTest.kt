package org.mensaplan.app

import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.*
import org.junit.Test

class SessionsTest {
    @Test fun technicalAuthErrorsDoNotRejectSavedCredentials() {
        MockWebServer().use { mock ->
            val sessions = Sessions { Portal(mock.url("/").toString()) }
            sessions.restore("Anna")
            val failures = listOf(MockResponse().setBody("{}"), MockResponse().setBody("""{"token":" "}"""),
                MockResponse().setBody("""{"error":true}"""), MockResponse().setResponseCode(400),
                MockResponse().setResponseCode(403), MockResponse().setResponseCode(422))
            for (failure in failures) {
                mock.enqueue(failure)
                assertThrows(PortalError::class.java) {
                    sessions.read("Anna", monday(today())) { "test" }
                }
            }
            mock.enqueue(MockResponse().setBody("""{"token":"new"}"""))
            mock.enqueue(MockResponse().setBody("""{"orderPlaceholder":[]}"""))
            sessions.read("Anna", monday(today())) { "test" }
            assertEquals(failures.size + 2, mock.requestCount)
        }
    }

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
            assertThrows(CredentialsRejected::class.java) { sessions.read("Anna", monday(today())) { "test" } }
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
            assertThrows(CredentialsRejected::class.java) { sessions.authenticate("Ben", "wrong") }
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

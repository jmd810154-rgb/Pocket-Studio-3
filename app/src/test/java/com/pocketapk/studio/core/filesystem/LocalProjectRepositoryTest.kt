package com.pocketapk.studio.core.filesystem

import com.pocketapk.studio.core.model.ProjectTemplateKind
import com.pocketapk.studio.core.model.SourceLanguage
import com.pocketapk.studio.core.model.UiTechnology
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class LocalProjectRepositoryTest {

    @Test
    fun `created project is persisted and can be retrieved`() = kotlinx.coroutines.runBlocking {
        val tmp = java.io.File(System.getProperty("java.io.tmpdir"), "pocket-test-${System.nanoTime()}")
        tmp.mkdirs()
        try {
            val repo = LocalProjectRepository(
                tmp,
                json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }
            )
            repo.load()
            val spec = NewProjectSpec(
                name = "Test App",
                packageName = "com.example.test",
                language = SourceLanguage.KOTLIN,
                ui = UiTechnology.XML_VIEWS,
                template = ProjectTemplateKind.EMPTY_KOTLIN_APP,
                minSdk = 24,
                targetSdk = 34
            )
            val created = repo.createProject(spec)
            assertNotNull(created.getOrNull())

            val fetched = repo.getProject(created.getOrNull()!!.id)
            assertNotNull(fetched)
            assertEquals("com.example.test", fetched!!.packageName)
        } finally {
            tmp.deleteRecursively()
        }
    }

    @Test
    fun `invalid package name is rejected`() = kotlinx.coroutines.runBlocking {
        val tmp = java.io.File(System.getProperty("java.io.tmpdir"), "pocket-test-${System.nanoTime()}")
        tmp.mkdirs()
        try {
            val repo = LocalProjectRepository(tmp, kotlinx.serialization.json.Json)
            repo.load()
            val spec = NewProjectSpec(
                name = "Bad",
                packageName = "no-dot-prefix",  // invalid: must contain at least one dot
                language = SourceLanguage.KOTLIN,
                ui = UiTechnology.XML_VIEWS,
                template = ProjectTemplateKind.EMPTY_KOTLIN_APP,
                minSdk = 24,
                targetSdk = 34
            )
            val result = repo.createProject(spec)
            assertNotNull("Expected a failure result", (result as? com.pocketapk.studio.core.common.AppResult.Failure))
        } finally {
            tmp.deleteRecursively()
        }
    }
}

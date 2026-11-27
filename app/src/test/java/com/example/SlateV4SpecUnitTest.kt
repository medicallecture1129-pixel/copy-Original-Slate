package com.example

import com.example.security.VaultCryptoManager
import com.example.security.VaultFolderKeyRecord
import com.example.security.VaultIndex
import com.example.security.VaultIndexEntry
import com.tom_roush.pdfbox.cos.COSName
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.PDPage
import com.tom_roush.pdfbox.pdmodel.PDPageContentStream
import com.tom_roush.pdfbox.pdmodel.common.PDRectangle
import com.tom_roush.pdfbox.pdmodel.font.PDType1Font
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.util.UUID

class SlateV4SpecUnitTest {

    @Test
    fun vaultCrypto_multiChunkStreamingRoundtripAndTamperRejection() {
        val dir = Files.createTempDirectory("slate_vault_test").toFile()
        try {
            val plain = File(dir, "sample.pdf")
            val enc = File(dir, "a9f4b2.enc")
            val dec = File(dir, "decrypted.pdf")
            val tamperedDec = File(dir, "tampered.pdf")

            // > 190 KB spans 3 streaming 64 KB GCM chunks
            val payload = ByteArray(195_000) { i -> ((i * 31 + 7) and 0xFF).toByte() }
            plain.writeBytes(payload)

            val masterKey = VaultCryptoManager.generateRandomAes256Key()
            assertTrue(VaultCryptoManager.encryptFileStreaming(plain, enc, masterKey))
            assertTrue(enc.exists())
            assertFalse(enc.readBytes().contentEquals(payload))

            assertTrue(VaultCryptoManager.decryptFileStreaming(enc, dec, masterKey))
            assertArrayEquals(payload, dec.readBytes())

            // Flip 1 byte in encrypted payload -> GCM authentication must fail cleanly
            val corrupted = enc.readBytes()
            corrupted[corrupted.size / 2] = (corrupted[corrupted.size / 2].toInt() xor 0x5A).toByte()
            enc.writeBytes(corrupted)
            assertFalse(VaultCryptoManager.decryptFileStreaming(enc, tamperedDec, masterKey))
            assertFalse(tamperedDec.exists())
            assertEquals(
                "No .dec_ temp leak allowed after tamper",
                0,
                dir.listFiles()?.count { it.name.contains(".dec_") } ?: 0
            )
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun vaultCrypto_pinAndRecoveryKeyWrapUnwrapAndLockedIndexRoundtrip() {
        val dir = Files.createTempDirectory("slate_vault_idx").toFile()
        try {
            val salt = VaultCryptoManager.generateSaltBase64()
            val pin = "2580"
            val recoveryKey = VaultCryptoManager.generateRecoveryKey()
            assertTrue(recoveryKey.matches(Regex("^RK-[A-Z2-9]{4}-[A-Z2-9]{4}-[A-Z2-9]{4}$")))

            val masterKey = VaultCryptoManager.generateRandomAes256Key()
            val pinWrapKey = VaultCryptoManager.deriveKey256(pin, salt)
            val recWrapKey = VaultCryptoManager.deriveKey256(recoveryKey, salt)
            val wrongWrapKey = VaultCryptoManager.deriveKey256("9999", salt)

            val wrappedPin = VaultCryptoManager.wrapVaultKey(masterKey, pinWrapKey)
            val wrappedRec = VaultCryptoManager.wrapVaultKey(masterKey, recWrapKey)

            assertArrayEquals(masterKey, VaultCryptoManager.unwrapVaultKey(wrappedPin, pinWrapKey))
            assertArrayEquals(masterKey, VaultCryptoManager.unwrapVaultKey(wrappedRec, recWrapKey))
            assertNull(VaultCryptoManager.unwrapVaultKey(wrappedPin, wrongWrapKey))

            val indexFile = File(dir, "locked_index.enc")
            val indexKey = VaultCryptoManager.generateRandomAes256Key()
            val index = VaultIndex(
                version = 1,
                entries = listOf(
                    VaultIndexEntry(
                        documentId = "doc-1",
                        folderId = "fld-1",
                        vaultItemId = "vi-1",
                        encryptedFileName = "vi-1.enc",
                        originalName = "SecretNotes.pdf",
                        pageCount = 12,
                        sizeBytes = 4096L
                    )
                ),
                folderKeys = listOf(
                    VaultFolderKeyRecord(
                        folderId = "fld-1",
                        saltBase64 = salt,
                        wrappedByPinBase64 = wrappedPin,
                        wrappedByRecoveryBase64 = wrappedRec,
                        recoveryHashHex = VaultCryptoManager.hashSecret(recoveryKey, salt)
                    )
                )
            )
            assertTrue(VaultCryptoManager.saveVaultIndex(indexFile, index, indexKey))
            val loaded = VaultCryptoManager.loadVaultIndex(indexFile, indexKey)
            assertEquals(1, loaded.entries.size)
            assertEquals("SecretNotes.pdf", loaded.entries.first().originalName)
            assertEquals(1, loaded.folderKeys.size)

            val wrongIndex = VaultCryptoManager.loadVaultIndex(indexFile, VaultCryptoManager.generateRandomAes256Key())
            assertTrue(wrongIndex.entries.isEmpty())

            val wipeTarget = File(dir, "temp_plain.pdf").apply { writeBytes(ByteArray(4096) { 0x42 }) }
            assertTrue(VaultCryptoManager.secureWipeFile(wipeTarget))
            assertFalse(wipeTarget.exists())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun pdfIncrementalSave_appendsRevisionWithoutRewritingBasePdf() {
        val dir = Files.createTempDirectory("slate_inc_pdf").toFile()
        try {
            val pdfFile = File(dir, "large_notes.pdf")
            PDDocument().use { doc ->
                val page = PDPage(PDRectangle.A4)
                doc.addPage(page)
                PDPageContentStream(doc, page).use { cs ->
                    cs.setStrokingColor(37, 99, 235)
                    cs.setLineWidth(2f)
                    cs.moveTo(48f, 740f)
                    cs.lineTo(240f, 740f)
                    cs.stroke()
                }
                doc.save(pdfFile)
            }
            val initialSize = pdfFile.length()

            // Perform real PDFBox incremental save appending metadata & stream update
            PDDocument.load(pdfFile).use { loaded ->
                val p0 = loaded.getPage(0)
                p0.cosObject.setString(COSName.getPDFName("SLATE_INC_TAG"), "rev2")
                p0.cosObject.isNeedToBeUpdated = true
                loaded.documentCatalog.cosObject.isNeedToBeUpdated = true
                FileOutputStream(pdfFile, true).use { fos ->
                    loaded.saveIncremental(fos)
                }
            }

            assertTrue("Incremental save should append bytes", pdfFile.length() > initialSize)
            val rawText = pdfFile.readBytes().toString(Charsets.ISO_8859_1)
            val eofCount = rawText.split("%%EOF").size - 1
            assertTrue("Expected at least 2 %%EOF revisions, found $eofCount", eofCount >= 2)

            PDDocument.load(pdfFile).use { verified ->
                assertEquals(1, verified.numberOfPages)
                assertNotNull(verified.getPage(0).cosObject.getString(COSName.getPDFName("SLATE_INC_TAG")))
            }
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun appTrashUuidIsolation_preservesSameFilenameFromDifferentFolders() {
        val root = Files.createTempDirectory("slate_trash_test").toFile()
        try {
            val folderA = File(root, "Physics").apply { mkdirs() }
            val folderB = File(root, "Chemistry").apply { mkdirs() }
            val fileA = File(folderA, "Notes.pdf").apply { writeText("Physics notes") }
            val fileB = File(folderB, "Notes.pdf").apply { writeText("Chemistry notes") }

            val appTrashRoot = File(root, ".AppTrash").apply { mkdirs() }
            val trashIdA = UUID.randomUUID().toString()
            val trashIdB = UUID.randomUUID().toString()
            val trashedA = File(File(appTrashRoot, trashIdA).apply { mkdirs() }, fileA.name)
            val trashedB = File(File(appTrashRoot, trashIdB).apply { mkdirs() }, fileB.name)

            assertTrue(fileA.renameTo(trashedA))
            assertTrue(fileB.renameTo(trashedB))
            assertEquals("Physics notes", trashedA.readText())
            assertEquals("Chemistry notes", trashedB.readText())
            assertTrue(trashedA.absolutePath.contains(".AppTrash/$trashIdA/"))
            assertTrue(trashedB.absolutePath.contains(".AppTrash/$trashIdB/"))
        } finally {
            root.deleteRecursively()
        }
    }
}

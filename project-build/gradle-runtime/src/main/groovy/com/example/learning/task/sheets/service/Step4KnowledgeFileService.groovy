package com.example.learning.task.sheets.service

import com.example.learning.setup.root.structure.service.LearningDataPaths

import com.google.api.services.sheets.v4.Sheets
import com.google.api.client.googleapis.json.GoogleJsonResponseException
import org.gradle.api.GradleException
import org.yaml.snakeyaml.DumperOptions
import org.yaml.snakeyaml.LoaderOptions
import org.yaml.snakeyaml.Yaml
import org.yaml.snakeyaml.constructor.SafeConstructor

import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption

/**
 * STEP 4, deterministic, file-first Knowledge staging. No AI and no content QA.
 * STEP 4 only PREPAREs local files and checks completeness. It never writes
 * Knowledge C:N; STEP 5 publishes the reviewed Markdown.
 */
class Step4KnowledgeFileService {
    static final int CELL_LIMIT = 30_000
    static final int MAX_CELLS = 12
    static final String MANIFEST = 'manifest.yml'
    private static final long REQUEST_INTERVAL_NANOS = 1_100_000_000L
    private static final int RATE_LIMIT_RETRIES = 5
    private final SheetsMetadataReaderService reader
    private long lastReadRequestNanos = 0L
    private long lastWriteRequestNanos = 0L

    Step4KnowledgeFileService(
            SheetsMetadataReaderService reader = new SheetsMetadataReaderService()) {
        this.reader = reader
    }

    Map<String, Object> execute(
            File repositoryRoot, File moduleFolder,
            String fileUrl, String gid, String sheetName,
            String operation, boolean apply) {
        if (operation != 'PREPARE') {
            throw new GradleException(
                    'STEP 4 no longer publishes Knowledge: use STEP 5 publishStep5Summary.')
        }
        File root = repositoryRoot.canonicalFile
        File module = moduleFolder.canonicalFile
        if (module == root || !module.toPath().startsWith(root.toPath())) {
            throw new GradleException('STEP 4 must be run by a module-scoped Gradle task.')
        }
        String expectedModule = root.toPath().relativize(module.toPath())
                .toString().replace('\\', '/')
        File directory = stagingDirectory(root, sheetName)
        Map<String, Object> session = open(fileUrl, gid, false)
        if (session.tabTitle != sheetName) {
            throw new GradleException(
                    "Sheet name mismatch: -PsheetName='${sheetName}' but gid ${gid} is '${session.tabTitle}'.")
        }
        if (session.moduleLocation != expectedModule) {
            throw new GradleException(
                    "Sheet I3 module path mismatch: expected '${expectedModule}', found '${session.moduleLocation}'.")
        }
        if (!apply) throw new GradleException('PREPARE requires APPLY for local file creation.')
        return prepare(directory, session)
    }

    /** Exact tab title from -PsheetName is used as folder, not sanitized/renamed. */
    static File stagingDirectory(File root, String sheetName) {
        if (!sheetName || sheetName != sheetName.trim() ||
                hasInvalidPathCharacters(sheetName) ||
                sheetName in ['.', '..'] || sheetName.endsWith('.') ||
                sheetName.toUpperCase(Locale.ROOT).split('\\.')[0] in
                        ['CON', 'PRN', 'AUX', 'NUL', 'COM1', 'COM2', 'COM3', 'COM4',
                         'COM5', 'COM6', 'COM7', 'COM8', 'COM9', 'LPT1', 'LPT2',
                         'LPT3', 'LPT4', 'LPT5', 'LPT6', 'LPT7', 'LPT8', 'LPT9']) {
            throw new GradleException('Unsafe -PsheetName: must be an exact, Windows-safe tab title.')
        }
        File base = new File(LearningDataPaths.sourceAgentRoot(root), 'temp').canonicalFile
        File directory = new File(base, sheetName).canonicalFile
        if (!directory.toPath().startsWith(base.toPath()) ||
                directory == base) {
            throw new GradleException('STEP 4 staging folder escapes module-generate-agent/temp.')
        }
        return directory
    }

    /**
     * Root-only STEP 4 status refresh. Purely local: no Sheets credentials,
     * metadata requests, menu scans or worker Markdown writes.
     *
     * The per-row info YAML is authoritative. In particular, an empty info
     * status remains PENDING even if a worker has partially written the .md.
     * Validate every row before one atomic manifest write (or no write at all).
     */
    static Map<String, Object> refreshStatuses(File repositoryRoot, String sheetName) {
        File directory = stagingDirectory(repositoryRoot.canonicalFile, sheetName)
        File manifestFile = new File(directory, MANIFEST)
        if (!manifestFile.isFile()) {
            throw new GradleException('STEP 4 manifest not found: ' + manifestFile)
        }
        Map manifest = readYaml(manifestFile)
        if (manifest.schemaVersion != 1 || manifest.sheetName != sheetName ||
                !(manifest.spreadsheetId instanceof String) ||
                !manifest.spreadsheetId.trim() ||
                !(manifest.gid instanceof Number) ||
                !(manifest.moduleLocation instanceof String) ||
                !manifest.moduleLocation.trim() ||
                !(manifest.chapters instanceof List) ||
                !(manifest.rows instanceof List) || manifest.rows.isEmpty()) {
            throw new GradleException('Invalid STEP 4 manifest identity or row structure.')
        }

        Set<Integer> visited = new LinkedHashSet<>()
        Map<String, Integer> counts = [
                PENDING: 0, WRITTEN: 0, UPLOADED: 0, SKIPPED_EXISTING: 0
        ]
        int changed = 0
        List<Map> updatedRows = []
        for (Object item : manifest.rows) {
            if (!(item instanceof Map)) {
                throw new GradleException('Invalid STEP 4 manifest row.')
            }
            Map previous = item as Map
            int row = requireRow(previous.row)
            if (!visited.add(row) ||
                    previous.info != "row${row}-info.yml" ||
                    previous.markdown != "row${row}.md") {
                throw new GradleException("Duplicate or invalid STEP 4 manifest row ${row}.")
            }
            File infoFile = new File(directory, previous.info as String)
            File mdFile = new File(directory, previous.markdown as String)
            if (!infoFile.isFile() || !mdFile.isFile()) {
                throw new GradleException("Missing STEP 4 info/Markdown at row ${row}.")
            }
            Map info = readYaml(infoFile)
            if (info.row != row) {
                throw new GradleException("Info YAML row mismatch in ${infoFile.name}.")
            }
            String status = fileStatus(info, mdFile)
            counts[status] = counts[status] + 1
            Map updated = new LinkedHashMap(previous)
            if (previous.status != status) {
                updated.status = status
                changed++
            }
            updatedRows.add(updated)
        }

        if (changed > 0) {
            manifest.rows = updatedRows
            atomicWrite(manifestFile, dumpYaml(manifest))
        }
        return [
                status: changed ? 'REFRESHED' : 'UNCHANGED',
                directory: directory.toString(), total: updatedRows.size(),
                changed: changed,
                pending: counts.PENDING, written: counts.WRITTEN,
                uploaded: counts.UPLOADED, skippedExisting: counts.SKIPPED_EXISTING
        ]
    }

    /**
     * STEP 4 completion gate: local-only check, never reads/writes Google Sheets.
     * REFRESH is idempotent; READY requires every lesson to have finished
     * Markdown that fits the eventual STEP 5 C:N capacity.
     */
    static Map<String, Object> verifyComplete(File repositoryRoot, String sheetName) {
        Map refreshed = refreshStatuses(repositoryRoot, sheetName)
        if (refreshed.pending) {
            throw new GradleException(
                    "STEP 4 incomplete: ${refreshed.pending} PENDING row(s); " +
                    'all workers must finish before checkpoint.')
        }
        File directory = stagingDirectory(repositoryRoot.canonicalFile, sheetName)
        Map manifest = readYaml(new File(directory, MANIFEST))
        List rows = manifest.rows as List
        Set<Integer> expected = new LinkedHashSet<>()
        (manifest.chapters as List).each { Object raw ->
            if (!(raw instanceof Map) || !(raw.childRows instanceof List)) {
                throw new GradleException('STEP 4 invalid chapter list in manifest.')
            }
            (raw.childRows as List).each { Object child ->
                int row = requireRow(child)
                if (!expected.add(row)) {
                    throw new GradleException("STEP 4 duplicate child row ${row}.")
                }
            }
        }
        if (expected != (rows.collect { requireRow(it.row) } as Set) ||
                expected.size() != rows.size()) {
            throw new GradleException('STEP 4 manifest lesson rows do not match chapters.')
        }
        rows.each { Map record ->
            int row = requireRow(record.row)
            if (!(record.status in ['WRITTEN', 'UPLOADED', 'SKIPPED_EXISTING'])) {
                throw new GradleException("STEP 4 unfinished row ${row}.")
            }
            // Uploaded/skipped statuses may exist in legacy staging. STEP 4
            // no longer assigns them, but their local Markdown must be usable.
            splitFragments(readText(new File(directory, "row${row}.md")))
        }
        return [status: 'READY', rows: rows.size(),
                written: refreshed.written, legacyUploaded: refreshed.uploaded,
                legacySkipped: refreshed.skippedExisting, sheetWrites: 0]
    }

    protected static boolean hasInvalidPathCharacters(String value) {
        String invalid = '<>:"/\\\\|?*'
        for (int i = 0; i < value.length(); i++) {
            if (value.charAt(i) < 32 || invalid.indexOf((int) value.charAt(i)) >= 0) {
                return true
            }
        }
        return false
    }

    protected Map<String, Object> open(String fileUrl, String gid, boolean write) {
        Map<String, Object> session = write
                ? reader.openTabForWrite(fileUrl, gid)
                : reader.openTab(fileUrl, gid)
        // openTab performs metadata + I3 reads. Start the values-read limiter
        // from the end of that setup so the first row preflight is spaced too.
        lastReadRequestNanos = System.nanoTime()
        lastWriteRequestNanos = 0L
        return session
    }

    protected List<List<Object>> read(Map context, String a1Range) {
        String id = context.spreadsheetId as String
        String range = tabRange(context.tabTitle as String, a1Range)
        return executeRateLimited(false) {
            ((context.client as Sheets).spreadsheets().values()
                    .get(id, range).setValueRenderOption(
                            a1Range.startsWith('C') ? 'FORMULA' : 'FORMATTED_VALUE')
                    .execute().values ?: []) as List<List<Object>>
        }
    }

    /**
     * Google Sheets enforces per-user read and write quotas independently.
     * Keep each request class below 60/minute and retry transient 429 responses
     * with bounded exponential backoff. Updates are idempotent for the exact
     * row/range/value payload used by Sheets tasks (STEP 5 writes).
     */
    protected <T> T executeRateLimited(boolean write, Closure<T> action) {
        int retries = 0
        while (true) {
            awaitRequestSlot(write)
            if (write) {
                lastWriteRequestNanos = System.nanoTime()
            } else {
                lastReadRequestNanos = System.nanoTime()
            }
            try {
                return action.call()
            } catch (GoogleJsonResponseException error) {
                if (error.statusCode != 429 || retries >= RATE_LIMIT_RETRIES) {
                    throw error
                }
                long backoffMillis = Math.min(60_000L, 2_000L * (1L << retries))
                retries++
                sleepMillis(backoffMillis)
            }
        }
    }

    private void awaitRequestSlot(boolean write) {
        long lastRequest = write ? lastWriteRequestNanos : lastReadRequestNanos
        if (lastRequest <= 0L) return
        long remaining = REQUEST_INTERVAL_NANOS - (System.nanoTime() - lastRequest)
        if (remaining > 0L) {
            long millis = remaining / 1_000_000L
            int nanos = (int) (remaining % 1_000_000L)
            try {
                Thread.sleep(millis, nanos)
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt()
                throw new GradleException('Interrupted while pacing Google Sheets API requests.', interrupted)
            }
        }
    }

    private static void sleepMillis(long millis) {
        try {
            Thread.sleep(millis)
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt()
            throw new GradleException('Interrupted while backing off after Google Sheets HTTP 429.', interrupted)
        }
    }

    protected static String tabRange(String title, String range) {
        return "'${title.replace("'", "''")}'!${range}"
    }

    Map<String, Object> prepare(File directory, Map session) {
        String topic = entry(read(session, 'B1'), 0, 0)
        if (!topic?.trim()) throw new GradleException('STEP 4 B1 topic is blank.')
        List<List<Object>> header = read(session, 'I2:M3')
        List<Object> labels = header ? header[0] : []
        List<Integer> positions = []
        (0..<labels.size()).each { int index ->
            if (labels[index]?.toString()?.trim() == 'Special Note') positions.add(index)
        }
        if (positions.size() != 1) {
            throw new GradleException('Expected exactly one Special Note label in I2:M2.')
        }
        String note = entry(header, 1, positions.first())
        List<List<Object>> menu = read(session, 'A19:B')
        List<Map<String, Object>> chapters = parseMenu(menu)
        if (!chapters) throw new GradleException('STEP 4 menu is empty.')
        File manifestFile = new File(directory, MANIFEST)
        if (manifestFile.isFile()) verifyIdentity(readYaml(manifestFile), session)
        if (!directory.isDirectory() && !directory.mkdirs()) {
            throw new GradleException('Cannot create STEP 4 staging directory: ' + directory)
        }

        List<Map<String, Object>> rows = []
        chapters.each { Map chapter ->
            (chapter.children as List<Map>).each { Map child ->
                int row = child.row as int
                File infoFile = new File(directory, "row${row}-info.yml")
                File mdFile = new File(directory, "row${row}.md")
                if (!infoFile.exists() && mdFile.exists()) {
                    throw new GradleException("Orphan Markdown without info file: ${mdFile.name}")
                }
                if (!infoFile.exists()) {
                    atomicWrite(infoFile, dumpYaml([
                            row       : row,
                            topic     : topic,
                            specialNote: note,
                            menuLevel1: chapter.title,
                            menuLevel2: child.title,
                            status    : ''
                    ]))
                }
                Map info = readYaml(infoFile)
                if (info.row != row) {
                    throw new GradleException("Incorrect row in ${infoFile.name}; refusing to reuse.")
                }
                if (!mdFile.exists()) {
                    if (info.status?.toString()?.trim()) {
                        throw new GradleException("Missing written Markdown: ${mdFile.name}")
                    }
                    atomicWrite(mdFile, '')
                }
                String status = fileStatus(info, mdFile)
                rows.add([
                        row      : row,
                        parentRow: chapter.parentRow,
                        info     : infoFile.name,
                        markdown : mdFile.name,
                        status   : status
                ])
            }
        }
        Map manifest = manifest(session, chapters, rows)
        atomicWrite(manifestFile, dumpYaml(manifest))
        return [status: 'PREPARED', directory: directory.toString(),
                chapters: chapters.size(), rows: rows.size(),
                pending: rows.count { it.status == 'PENDING' },
                written: rows.count { it.status == 'WRITTEN' },
                uploaded: rows.count { it.status == 'UPLOADED' },
                skipped: rows.count { it.status == 'SKIPPED_EXISTING' }]
    }

    /**
     * STEP 4 parser does not require any chapter filename.
     * Parent row: A chapter title and (after STEP 3 PHASE 2) B filename.
     * Child row: B lesson title and (after STEP 3 ID task) stable A ID.
     * Keep supporting the earlier empty B-parent/A-child layout for reruns.
     * Do not confuse a chapter title that resembles an ID with a lesson.
     */
    static List<Map<String, Object>> parseMenu(List<List<Object>> table) {
        if (entry(table, 0, 0) != 'Menu Cấp 1' ||
                entry(table, 0, 1) != 'Menu Cấp 2') {
            throw new GradleException('STEP 4 expects menu headers A19/B19.')
        }
        List<Map<String, Object>> chapters = []
        boolean gap = false
        for (int index = 1; index < table.size(); index++) {
            int row = 19 + index
            String a = entry(table, index, 0)
            String b = entry(table, index, 1)
            if (!a && !b) { gap = true; continue }
            if (gap) throw new GradleException("Menu has gap before row ${row}.")
            boolean hasParent = !chapters.isEmpty()
            boolean parentFilename = b ==~ /(?i)[a-z][a-z0-9]*\.md/
            boolean childId = hasParent && a && b && !parentFilename &&
                    MenuLessonIdService.isLessonId(a)
            if (a && b && !parentFilename && !childId) {
                throw new GradleException(
                        "Ambiguous STEP 4 Menu row ${row}: A contains text but B is not a chapter filename; " +
                        'expected A child ID/B lesson title or A parent title/B .md filename.')
            }
            if (a && !childId) {
                chapters.add([
                        parentRow: row,
                        title    : a,
                        filename : b,
                        children : []
                ])
            } else {
                if (!hasParent || !b) {
                    throw new GradleException("Invalid Menu Cấp 2 at row ${row}.")
                }
                if (childId && chapters.last().filename) {
                    String filename = chapters.last().filename as String
                    String base = ReadmeSheetImportService.slugFromStem(
                            filename.substring(0, filename.length() - 3))
                    if (!(a ==~ /\Q${base}\E-[0-9]{3,}/)) {
                        throw new GradleException(
                                "STEP 4 child ID at A${row} does not match chapter base '${base}'.")
                    }
                }
                (chapters.last().children as List<Map>).add([
                        row  : row,
                        title: b
                ])
            }
        }
        if (chapters.any { !(it.children as List) }) {
            throw new GradleException('STEP 4 found chapter without child rows.')
        }
        return chapters
    }

    static List<String> splitFragments(String markdown) {
        if (!markdown?.trim()) throw new GradleException('STEP 4 Markdown is empty.')
        List<String> parts = []
        int offset = 0
        while (offset < markdown.length()) {
            if (parts.size() >= MAX_CELLS) {
                throw new GradleException('STEP 4 Markdown exceeds C:N (12 × 30000 UTF-16 units).')
            }
            int start = offset, units = 0
            while (offset < markdown.length()) {
                int cp = markdown.codePointAt(offset)
                int size = Character.charCount(cp)
                if (units + size > CELL_LIMIT) break
                units += size
                offset += size
            }
            parts.add(markdown.substring(start, offset))
        }
        return parts
    }

    protected static String fileStatus(Map info, File mdFile) {
        String value = info.status == null ? '' : info.status.toString().trim()
        if (!(value in ['', 'WRITTEN', 'UPLOADED', 'SKIPPED_EXISTING'])) {
            throw new GradleException("Unexpected STEP 4 status '${value}' in ${mdFile.name}.")
        }
        if (value && !readText(mdFile).trim()) {
            throw new GradleException("STEP 4 status ${value} but Markdown empty: ${mdFile.name}.")
        }
        return value ?: 'PENDING'
    }

    protected static int requireRow(Object value) {
        if (!(value instanceof Number) || (value as int) < 20) {
            throw new GradleException('Invalid STEP 4 manifest row number.')
        }
        return (value as Number).intValue()
    }

    protected static void verifyIdentity(Map manifest, Map session) {
        if (manifest.schemaVersion != 1 ||
                manifest.spreadsheetId != session.spreadsheetId ||
                manifest.gid?.toString() != session.sheetId?.toString() ||
                manifest.sheetName != session.tabTitle ||
                manifest.moduleLocation != session.moduleLocation) {
            throw new GradleException('STEP 4 staging manifest belongs to a different Sheet/module.')
        }
    }

    protected static Map manifest(Map session, List<Map<String, Object>> chapters,
                                List<Map<String, Object>> rows) {
        return [
                schemaVersion : 1,
                spreadsheetId : session.spreadsheetId,
                gid           : Integer.parseInt(session.sheetId as String),
                sheetName     : session.tabTitle,
                moduleLocation: session.moduleLocation,
                chapters      : chapters.collect { Map chapter ->
                    [
                            parentRow: chapter.parentRow,
                            title: chapter.title,
                            childRows: (chapter.children as List<Map>).collect { it.row }
                    ]
                },
                rows          : rows
        ]
    }

    protected static String entry(List<List<Object>> table, int row, int col) {
        if (!table || row >= table.size() || !table[row] ||
                col >= table[row].size() || table[row][col] == null) return ''
        return table[row][col].toString()
    }

    protected static String readText(File file) {
        return new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8)
    }

    protected static Map readYaml(File file) {
        try {
            LoaderOptions options = new LoaderOptions()
            options.setAllowDuplicateKeys(false)
            Object result = new Yaml(new SafeConstructor(options))
                    .load(readText(file))
            if (!(result instanceof Map)) {
                throw new GradleException("STEP 4 YAML is not a map: ${file.name}")
            }
            return result as Map
        } catch (GradleException exception) {
            throw exception
        } catch (Exception error) {
            throw new GradleException("Cannot read STEP 4 YAML: ${file.name}", error)
        }
    }

    protected static String dumpYaml(Map value) {
        DumperOptions options = new DumperOptions()
        options.setDefaultFlowStyle(DumperOptions.FlowStyle.BLOCK)
        options.setAllowUnicode(true)
        options.setPrettyFlow(true)
        options.setIndent(2)
        return new Yaml(options).dump(value)
    }

    protected static void atomicWrite(File target, String content) {
        Path path = target.toPath()
        Files.createDirectories(path.parent)
        Path temporary = Files.createTempFile(path.parent, '.step4-', '.tmp')
        try {
            Files.write(temporary, content.getBytes(StandardCharsets.UTF_8))
            Files.move(temporary, path, StandardCopyOption.REPLACE_EXISTING)
        } finally {
            Files.deleteIfExists(temporary)
        }
    }
}

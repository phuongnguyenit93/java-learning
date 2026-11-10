# STEP 4 — Tạo Knowledge README cho từng mục Menu Cấp 2



## Mục tiêu

Tạo câu trả lời **Markdown README hoàn chỉnh** cho từng mục **Menu Cấp 2** trong Google Sheets. **Một sub-worker xử lý đúng một mục cấp 2/một hàng**. Prime điều phối theo Mode A/B của session: A tối đa 3 worker, B tối đa N do user chỉ định (thiếu N → BLOCKER), tính cả ACTIVE + SLEEPING, theo `PRIME_RULES.md §0`. **Worker ghi `QA PASS` hoặc `QA FAIL` vào P cùng hàng, chỉ khi FAIL mới ghi lý do vào Q.** Nếu bài đã soạn nhưng Google Sheets từ chối ghi/không thể xác nhận kết quả (đặc biệt **429**), Worker lưu nguyên bài và QA nội dung thành **hai file cục bộ** tại `module-generate-agent/temp/${SHEET_NAME}/`. **Prime ưu tiên hàng đợi khôi phục từ `temp/`, tạm dừng giao bài mới khi còn backup chưa giải quyết; Prime dùng trực tiếp nội dung đã soạn để khôi phục lên Sheet khi có thể.** Chỉ dọn P/Q và chốt STEP sau khi không còn fallback chưa đồng bộ/blocker.

STEP 4 **dùng trực tiếp nội dung Menu Cấp 2 làm đề bài**. Không tạo bước trung gian “Câu hỏi cho AI” và không ép đổi tiêu đề chủ đề thành một câu hỏi mới. Nếu mục cấp 2 đã là câu hỏi thì trả lời chính câu đó; nếu là tên chủ đề/yêu cầu thì trình bày bài học đúng nội dung đó.

**QUY TẮC BẮT BUỘC — STEP 4 CHỈ FILL-ONLY:** Chỉ tạo README cho Menu Cấp 2 mà **toàn bộ 12 ô C:N cùng hàng trống**. Hàng có bất kỳ dữ liệu cũ nào do Prime phân loại `SKIPPED_EXISTING`, **không giao Worker, không review hoặc ghi đè**; STEP 5 xử lý nội dung cũ. **Prime duy nhất kiểm kê, preflight C:N, chọn hàng an toàn và phân công; không preflight P/Q cho assignment mới**. Worker chỉ đọc sáu ô nguồn, soạn/ghi Knowledge C:N, readback, ghi kết quả QA P/Q và readback QA; không kiểm tra Protected Ranges/ownership/writer. **Ngoại lệ sửa trong STEP 4 chỉ dành cho Prime sửa bài `NEW_FILL` thuộc STEP 4 bị QA FAIL, kể cả backup từ phiên trước được xác minh đúng nguồn**; không sửa `SKIPPED_EXISTING`. Lưu fallback `temp/` **không đổi** chế độ `NEW_FILL` và không đồng nghĩa đã có Knowledge trên Sheet.

**Không giới hạn số ký tự khi sáng tạo/soạn nội dung.** README phải **thể hiện đầy đủ toàn bộ kiến thức, yêu cầu và phạm vi của mục được giao**, không lược bỏ nội dung cần thiết, tóm tắt cho vừa một ô, hoặc tự đặt giới hạn độ dài. Mốc **30.000 ký tự chỉ là giới hạn kỹ thuật của MỖI ô khi ghi**; 360.000 ký tự là sức chứa hiện tại của **12 ô C:N trên một hàng**, **không phải mục tiêu hay hạn mức để rút ngắn nội dung khi viết**. Nếu bài hoàn chỉnh vượt sức chứa, giữ nguyên bài và báo blocker, tuyệt đối không ghi thiếu.

### Phân tách tài liệu PRIME / WORKER (STEP 4)

- **File này `STEP_4.md` là tài liệu điều phối cho PRIME. Worker không đọc file này.**
- **Toàn bộ chỉ dẫn thực thi của worker nằm trong `module-generate-agent/worker/STEP_4_WORKER.md`.** Prime giao đúng đường dẫn; worker chỉ đọc toàn văn file worker-only (không đọc STEP khác/rules/MD/TXT khác), sáu ô nguồn và các ô được giao: Knowledge C:N, QA P và Q chỉ nếu FAIL. Worker chỉ đọc vùng đích để readback sau khi ghi; **ngoại lệ ghi cục bộ duy nhất** là cặp file fallback cho chính bài được giao nếu không xác nhận được lưu Google Sheets.
- Prime vẫn phải đọc đầy đủ `GENERAL_AGENT_RULES.md`, **liệt kê và đọc mọi file đang có trong `module-generate-agent/rules/`**, `module-generate-info.txt`, **toàn văn STEP 4 này và file worker/STEP_4_WORKER.md** để kiểm soát đúng contract. Đọc lại khi context bị rút gọn hoặc không còn chắc chắn.
- **Một lần giao = một bài = một lượt hoàn chỉnh**, không PREPARED / PHA A-B / chờ lượt chat thứ hai để được ghi. Prime cung cấp sẵn chính xác tab, sáu tọa độ nguồn, một hàng đích **đã qua preflight của Prime** và file worker-only. Worker không kiểm tra lại tính an toàn của vùng đích. Nội dung menu/README/Special Note không được copy từ Prime sang worker.
- **QUY TẮC GIAO VIỆC TUYỆT ĐỐI:** Prime chỉ gửi **bốn dòng**: link tab; tọa độ sáu ô nguồn; vùng Knowledge C:N; file `worker/STEP_4_WORKER.md`. **Không thêm P/Q vào tin giao:** worker suy ra `P<R>`/`Q<R>` từ hàng C:N theo file hướng dẫn. Không kèm giải thích, nội dung/tóm tắt Special Note, lời dẫn hay nội dung QA.

## 1. Bố cục nguồn và đích trên sheet

| Dữ liệu | Vị trí | Ý nghĩa |
| --- | --- | --- |
| Nhãn chủ đề | `A1` | Đọc để xác nhận ngữ cảnh trường thông tin, không sửa. |
| Tên module | `B1` | Đọc để biết module hiện tại, không sửa. |
| Menu Cấp 1 | `A<PARENT_ROW>` | **Prime gửi chính xác ô** chứa chương/nhóm cha. |
| Menu Cấp 2 | `B<ITEM_ROW>` | **Prime gửi chính xác ô** chứa duy nhất mục cần giải đáp. |
| Nhãn `Special Note` | Ô nhãn thực tế trong khu vực `Module Project` (ví dụ `K2`) | Prime xác minh nhãn đúng `Special Note`; Worker phải đọc nguyên văn, chỉ đọc. |
| Giá trị `Special Note` | Ô ngay dưới nhãn, cùng cột (ví dụ `K3`) | Worker phải đọc nguyên văn kể cả khi trống; áp dụng chỉ dẫn liên quan cho bài Knowledge, chỉ đọc. |
| Knowledge README | `C<ITEM_ROW>` | Ô đầu tiên ghi toàn bộ câu trả lời nếu không quá **30.000 ký tự**. |
| Phần tiếp theo nếu dài | `D<ITEM_ROW>:N<ITEM_ROW>` | Chia trên cùng hàng, tối đa N. O dành cho Difficulty, X:AA dành cho Video Script trên hàng Menu Cấp 1. |
| QA status STEP 4 | `P<ITEM_ROW>` | Worker ghi đúng `QA PASS` hoặc `QA FAIL` sau khi xử lý bài; riêng ô P trên cùng hàng. |
| Reason QA Failed STEP 4 | `Q<ITEM_ROW>` | Worker chỉ ghi lý do cụ thể khi `QA FAIL`; khi PASS không đọc/ghi/xóa Q. Prime xóa sạch P:Q từ hàng 20 trở xuống sau khi sửa hết lỗi QA. |

### Local fallback khi không ghi/xác nhận được Google Sheets

- Sau khi Worker **soạn Markdown hoàn chỉnh và chốt Content QA**, nếu Google Sheets thực sự từ chối WRITE, trả **429**, lỗi quyền truy cập ô/403, quota, timeout hoặc lỗi connector khiến không biết chắc nội dung đã lưu, Worker phải lưu cục bộ **đúng hai file**. Tương tự nếu readback Knowledge hoặc QA P/Q thất bại khiến kết quả chưa được xác nhận. Không tự retry/overwrite mù trên Sheet, không chuyển sang Browser.
- Đường dẫn: `/java-learning/module-generate-agent/temp/${SHEET_NAME}/`, với `SHEET_NAME` là tên tab thực tế; thay ký tự không hợp lệ với hệ điều hành nếu cần nhưng không cho đường dẫn thoát khỏi `temp`. Tên cặp file chứa **số hàng B của mục**, Spreadsheet ID và slug ngắn từ tiêu đề, ví dụ `row-21_1abcXYZ_conceptual-data-model.md` và `row-21_1abcXYZ_conceptual-data-model.yml`. Không được âm thầm ghi đè file cũ.
- `.md` lưu **nguyên văn toàn bộ chuỗi Markdown đã soạn**, trước khi chia 30.000 ký tự một ô. `.yml` chỉ có hai khóa: `qaStatus: "QA PASS"` hoặc `qaStatus: "QA FAIL"`, và `qaReason: ""` nếu PASS hoặc lý do **chất lượng nội dung** nếu FAIL. **429/quyền truy cập không phải QA FAIL**, lỗi Google Sheets báo riêng cho Prime. Worker readback cả hai file để đảm bảo dữ liệu đã lưu.
- Worker báo `STATUS=BLOCKER` và `LOCAL_FALLBACK=SAVED` kèm đường dẫn hai file, `CONTENT_QA`, trạng thái Sheet `FAILED/UNVERIFIED` và nguyên nhân thực tế. Nếu không lưu được file hoặc file cũ xung đột, báo blocker rõ ràng; không khẳng định thành công. **Lưu `temp/` không đồng nghĩa Knowledge hoặc QA đã lên Google Sheets.**
- Prime ghi nhận **`PENDING_LOCAL_FALLBACK` riêng từng hàng**, không tính `NEW_FILL_DONE`/Sheet QA PASS, không coi là `SKIPPED_EXISTING` đã hoàn tất. Prime **chủ động phục hồi bằng bản Markdown/YAML đã lưu** theo quy trình dưới đây, không yêu cầu Worker soạn lại. Trước mọi WRITE, Prime **đối chiếu cả cặp file fallback với C:N và P/Q hiện tại** (timeout có thể đã ghi một phần); không ghi đè dữ liệu khác, không replay mù và không xóa backup. Chỉ đánh dấu đã giải quyết sau khi Knowledge + QA trên Sheet được readback PASS.

### Hàng đợi khôi phục tạm thời — PRIME ONLY, ưu tiên hơn phân công bài mới

1. **Khởi động/tái tiếp tục:** Sau khi xác minh đúng spreadsheet ID, tab name và gid, Prime quét `temp/${SHEET_NAME}/` để tìm cặp `row-<ROW>_<SPREADSHEET_ID>_<SLUG>.md/.yml` của **đúng spreadsheet/tab**, kể cả khi chưa nhận được báo cáo Worker vì mất context. Prime tự tạo/cập nhật file journal **`temp/${SHEET_NAME}/step4-recovery-<SPREADSHEET_ID>-<GID>.json`** (Prime sở hữu, Worker không đọc/ghi). Journal là chỉ mục có thể dựng lại từ cặp backup và Sheet, không phải nguồn nội dung; cặp `.md/.yml` mới là nguồn khôi phục. Ghi `spreadsheetId`, `gid`, `sheetName`, danh sách `items` và cho từng item `row`, `originalMdPath`, `originalYmlPath`, `activeMdPath`, `activeYmlPath`, `status`, `lastError`. `status` thuộc `PENDING_RECOVERY`, `QA_REPAIR_REQUIRED`, `SHEET_UNVERIFIED`, `CONFLICT`, `RECOVERED`. Dùng key duy nhất `(spreadsheetId, gid, row)`; nếu có hai cặp khác nội dung cho cùng key **mà không có provenance Prime-approved trong journal**, thiếu file, sai tab/gid, sai tên bài hoặc YAML hỏng → `CONFLICT`, giữ nguyên file gốc, không giao worker và không tự chọn bản tùy ý. Với journal bị mất/stale, quét file và readback Sheet để phục hồi trạng thái, không coi `RECOVERED` cũ là bằng chứng độc lập.
2. **Chặn phân công mới:** Hễ có bất kỳ `PENDING_RECOVERY`/`QA_REPAIR_REQUIRED`/`SHEET_UNVERIFIED`/`CONFLICT` cho tab đang xử lý, Prime **dừng ngay việc giao/spawn thêm Worker cho mọi hàng `PENDING_EMPTY` trong tab**, ưu tiên phục hồi toàn bộ backlog. Các Worker đã ACTIVE vẫn hoàn thành lượt đang làm, báo kết quả và SLEEPING; Prime tiếp nhận mọi backup mới, không đánh thức họ làm hàng khác. Trong phiên mới, **quét temp trước quyết định phân công đầu tiên**. Không xóa trạng thái chờ để lách chặn; chỉ tiếp tục NEW_FILL khi không còn backup chưa giải quyết. Quy tắc này là ngoại lệ ưu tiên cho STEP 4 so với nhịp giao việc tiếp theo trong `rules/PRIME_RULES.md §1`.
3. **Đọc và QA backup trước khôi phục:** Prime kiểm tra `.md` nguyên vẹn, không rỗng, ≤360.000 ký tự theo cùng cách đếm Unicode/UTF-16 của W3; `.yml` đúng **hai khóa** `qaStatus`, `qaReason` và giá trị hợp lệ. Xác minh đúng spreadsheet, gid, tên tab, hàng B hiện tại, Menu cha và Special Note; đối chiếu assignment ledger nếu có, kiểm tra Markdown có phù hợp **nguồn Sheet hiện tại** hay không (nếu nguồn đã đổi hoặc không chứng minh được bài vẫn phù hợp → `CONFLICT`). Prime QA lại Knowledge. Nếu backup `QA FAIL` hoặc Prime phát hiện lỗi nội dung, ghi `QA_REPAIR_REQUIRED` và **Prime tự sửa bài NEW_FILL dựa trên backup**, tạo **cặp `.md/.yml` phiên bản Prime mới có tên khác**, giữ nguyên cặp Worker làm bằng chứng; journal ghi rõ `original*Path` và `active*Path` sang phiên bản đã QA PASS để phân biệt hai cặp hợp lệ của cùng hàng. Không gọi Worker tạo lại bài. Không dùng lỗi 429 làm lý do QA FAIL.
4. **Đối chiếu và phục hồi bằng Google Sheets connector:** Prime **đọc C:N và P/Q ngay trước khôi phục** (đây là ngoại lệ read P/Q dành riêng cho Prime recovery; quy tắc không preflight P/Q khi giao NEW_FILL vẫn giữ nguyên). Chia Markdown nguyên văn theo W3. Nếu C:N trống hoàn toàn, ghi đúng các fragment cần dùng. Nếu C:N đã khớp 100% toàn văn, **không ghi lại Knowledge**, chỉ hoàn thiện QA ở P/Q. Nếu C:N đã ghi dở, chỉ được điền các ô còn trống **khi mọi ô không trống khớp chính xác fragment dự kiến ở đúng vị trí, không có fragment thừa/formula/chip**; bất kỳ sai khác → `CONFLICT`, không overwrite. Chỉ ghi giá trị, không sửa format/notes/validations và không dùng Browser. Sau WRITE đọc đủ C:N, ghép không separator và đối chiếu nguyên văn; QA phải PASS mới ghi/readback `P<R>="QA PASS"` (Q chỉ xử lý theo quy tắc Prime sửa QA FAIL; không chạm Q khi chỉ khôi phục PASS). Nếu đọc/ghi/readback có 429, 403, timeout hoặc kết quả không chắc chắn → `SHEET_UNVERIFIED`, giữ backup, **dừng lượt phục hồi trên Sheet**; không retry dồn dập, không ghi đè mù, không giao bài mới. Chỉ thử lại ở lượt kiểm tra tiếp theo khi connector có thể truy cập hoặc theo hướng dẫn retry thực tế của dịch vụ.
5. **Kết thúc backlog:** Chỉ chuyển `RECOVERED` và tăng `NEW_FILL_DONE` khi Prime đã QA PASS và **cả Knowledge C:N lẫn P/Q cần thiết đều readback đúng**. Bài đã khôi phục là `NEW_FILL` của STEP 4, không được chuyển thành `SKIPPED_EXISTING`. Giữ nguyên cặp backup và journal cho đến ít nhất sau khi STEP 4 checkpoint thành công; không xóa tự động. Nếu còn `CONFLICT`, QA chưa sửa được, hoặc Sheet chưa xác nhận, giữ blocker và dừng giao bài mới, báo số hàng `PENDING_LOCAL_FALLBACK`, đường dẫn và nguyên nhân. Sau khi backlog bằng 0, Prime mới **tiếp tục** hàng `PENDING_EMPTY` khác theo thứ tự ban đầu. Không phải gọi Worker chỉ để upload/QA lại bài đã lưu.

Mẫu journal do **Prime tạo khi thực sự có fallback** (không tạo file rỗng cho mỗi tab, thay placeholder bằng giá trị đã xác minh; cập nhật và readback file sau mỗi thay đổi trạng thái):

```json
{
  "schemaVersion": 1,
  "spreadsheetId": "1abcXYZ",
  "gid": 700001,
  "sheetName": "Example Tab",
  "items": [
    {
      "row": 21,
      "originalMdPath": "row-21_1abcXYZ_conceptual-data-model.md",
      "originalYmlPath": "row-21_1abcXYZ_conceptual-data-model.yml",
      "activeMdPath": "row-21_1abcXYZ_conceptual-data-model.md",
      "activeYmlPath": "row-21_1abcXYZ_conceptual-data-model.yml",
      "status": "PENDING_RECOVERY",
      "lastError": "HTTP 429"
    }
  ]
}
```

Các path trong journal là **tên file tương đối bên trong đúng `temp/${SHEET_NAME}/`**, không cho `..`, đường dẫn tuyệt đối hoặc file ngoài thư mục này. Khi Prime sửa QA, thêm cặp file mới cùng thư mục và chỉ đổi `active*Path` sau khi xác minh nội dung mới; `original*Path` giữ nguyên. Prime không ghi dữ liệu mẫu vào Sheet hoặc xem journal là bằng chứng ghi thành công.

- Ví dụ về tọa độ: Menu Cấp 1 `A20`, Menu Cấp 2 `B21` thì Knowledge ghi từ `C21`, nếu dài tiếp tục D21 ... tối đa N21. **Ngoại lệ duy nhất ngoài C:N cho worker là P21 (QA) và Q21 (lý do nếu FAIL)**; không ghi O hoặc R trở đi.
- **Chia nguyên văn Markdown hoàn chỉnh thành các phần tối đa 30.000 ký tự theo thứ tự C→N cùng hàng**, phần cuối dưới 30.000 giữ nguyên một ô. Nếu tổng bài ≤30.000, chỉ ghi C; 62.000 → C=30.000, D=30.000, E=2.000; 60.000 → C=30.000, D=30.000. Không cắt đôi Unicode; sức chứa Knowledge tối đa 360.000 ký tự. Nếu vượt sức chứa thì báo blocker, không cắt nội dung, không dùng O hoặc **P/Q là cột QA** để chứa Markdown.
- **Chỉ giao NEW_FILL cho hàng trống:** Nếu C:N có bất kỳ dữ liệu nào **không thuộc bài fallback đã xác minh**, dù C trống nhưng D:N có nội dung, hàng đó là `SKIPPED_EXISTING` và không giao Worker. Nếu dữ liệu thuộc cặp fallback, Prime xử lý theo recovery (có thể do WRITE trước đó đã lưu một phần); không phân loại nhầm thành bài cũ. STEP 4 không đánh giá/sửa các bài `SKIPPED_EXISTING`; STEP 5 mới cải thiện nội dung cũ. Worker nhận hàng đã được Prime duyệt và chỉ soạn, ghi, readback bài mới của mình.
- Các hàng chứa **Menu Cấp 1** (`A` có tiêu đề; `B` cùng hàng ban đầu trống và được worker **STEP 5** điền filename .md về sau) **không phải nhiệm vụ STEP 4**; không tạo câu trả lời ở `C` của những hàng này.
- Giữ nguyên header Menu tại `A18:B19` và header “Câu trả lời” tại `C19:N19`. Các ô `O19:S19` không thuộc vùng câu trả lời. **Không sửa A/B, hai ô Special Note**, Roadmap, Video hay tab khác.
- Không tự suy ra hàng cha bằng cách quét lịch sử trong worker: **Prime trực tiếp xác định và cung cấp cả `A<PARENT_ROW>` lẫn `B<ITEM_ROW>`**. Hàng cha có thể không liền kề hàng con.

## 2. Quy định dành cho Prime — xác định sheet và phân công

1. **Đọc đủ bộ tài liệu ở cổng context bên trên** trước khi điều phối và tuân thủ quy tắc worker pool. STEP 4 dùng **Mode A/B của session (A=3 mặc định; B=N do user chỉ định, thiếu N → BLOCKER; tính cả ACTIVE + SLEEPING)**. Không mang mode sang session khác. **Nếu người dùng đã loại trừ worker cụ thể hoặc yêu cầu dừng, không sử dụng worker đó và không giao tiếp việc cho đến khi có yêu cầu tiếp tục.** Một worker chỉ nhận **một câu hỏi/mục cấp 2 tại một thời điểm**.
2. **Prime đọc `module-generate-agent/module-generate-info.txt`** để lấy URL gốc ở nhãn `Excel Page URL`, cùng mapping `<TÊN MODULE> sheet id : <SHEET_ID>`. Lập link trực tiếp đến tab bằng `<URL_GỐC>/edit?gid=<SHEET_ID>#gid=<SHEET_ID>` (chuẩn hóa URL trước khi ghép). `SHEET_ID` chính là **gid của tab**, không phải spreadsheet/file ID.
3. **Xác minh đúng module trước khi giao:** Đối chiếu tab/gid, ô `A1` và `B1`. Nếu thiếu mapping, tên tab hoặc `B1` không khớp, báo `BLOCKER`, không đoán tab.
   - **Xác định chính xác hai tọa độ Special Note trên chính tab:** tìm ô tiêu đề có đúng nhãn `Special Note` trong khu vực `Module Project`; ô giá trị phải nằm **ngay bên dưới, cùng cột**. Xác minh nhãn duy nhất, đúng cấu trúc, cả hai ô tồn tại và đọc được. `K2/K3` chỉ là ví dụ hiện tại, **không tự mặc định tọa độ**. Nếu nhãn thiếu/trùng/mơ hồ hoặc ô giá trị không đọc được: `BLOCKER: SPECIAL NOTE LOCATION`, không giao bài. Ô giá trị trống vẫn hợp lệ và **phải gửi hai tọa độ**. Prime chỉ gửi địa chỉ ô, **không chuyển nội dung, diễn giải hay tóm tắt Special Note** cho worker.
4. **Prime quét toàn bộ A/B của vùng Menu từ hàng 20 và tình trạng C:N trên đúng các hàng Menu Cấp 2 trước khi giao Worker** để lập danh sách nhiệm vụ. Đây chỉ là **kiểm kê ô đã có giá trị hay chưa**, không đọc, phân tích hoặc đánh giá nội dung bài cũ. **Trước khi chọn hàng giao Worker**, Prime quét cặp fallback và journal trong `temp/${SHEET_NAME}/`, xây lại backlog và **xử lý hàng đợi khôi phục theo mục trên trước**.
   - Gặp hàng có `A` là Menu Cấp 1: ghi nhận tọa độ ô cha **bất kể B cùng hàng trống hay đã có filename .md hợp lệ do STEP 5 đặt**. Không coi B hàng cha là một bài cấp 2.
   - Gặp hàng có `B` là Menu Cấp 2 và `A` trống: ghép với ô Menu Cấp 1 gần nhất ở phía trên, ghi nhận **`PARENT_CELL` và `ITEM_CELL`**, cùng `OUTPUT_START = C` của hàng mục con.
   - Nếu không xác định được cha, hàng có A/B cùng chứa dữ liệu **không phải một filename .md hợp lệ ở B cha**, hoặc menu mơ hồ: **báo blocker** cho hàng đó, không giao theo suy đoán.
   - **Phân loại toàn tab do Prime thực hiện:** `PENDING_EMPTY` khi cả C:N trống, `SKIPPED_EXISTING` khi bất kỳ C:N có dữ liệu **và không có backup của cùng bài**. Hàng có fallback **chưa khôi phục** được phân loại ưu tiên `PENDING_LOCAL_FALLBACK`, kể cả khi C:N đã có fragment do WRITE trước đó; hàng có backup `RECOVERED` và readback xác nhận được tính `NEW_FILL_DONE`, không coi là bài cũ. Formula/chip hoặc thực sự không đọc được vùng Knowledge đích → Prime báo `BLOCKER: TARGET_CONFLICT`/`TARGET_READ_FAILED`. **Không kiểm tra trạng thái hay nội dung P/Q trước khi giao hàng NEW_FILL; riêng Prime recovery cần đọc P/Q để xác minh ghi dở.** Không yêu cầu Protected Ranges/quyền từng ô/người đang mở Sheet. Ownership là assignment ledger: một worker/hàng. Chỉ giao hàng đã preflight C:N theo thứ tự tăng dần **sau khi backlog recovery bằng 0**. Thống kê `TOTAL_MENU_ITEMS`, `SKIPPED_EXISTING`, `PENDING_EMPTY`, `PENDING_LOCAL_FALLBACK`, `ACTIVE`, `NEW_FILL_DONE`, `QA_PASS`, `QA_FAIL`, `BLOCKER`, `FAILED`. Session mới kiểm kê lại vùng Knowledge theo trạng thái thực tế, không review bài cũ.
5. **Chỉ sau khi recovery backlog đã bằng 0**, kiểm tra trạng thái toàn bộ worker pool trước khi phân công/spawn và tuân thủ `GENERAL_AGENT_RULES.md`:
   - Ưu tiên **tái sử dụng worker SLEEPING**; không spawn mới khi còn worker SLEEPING.
   - Không vượt quá **giới hạn pool Mode A/B của session (A=3 mặc định; B=N do user chỉ định)** gồm ACTIVE và SLEEPING. Mỗi lệnh spawn chỉ tạo một worker, chờ kết quả trước khi tạo tiếp. Nếu pool có sẵn vượt giới hạn áp dụng cho session, dừng việc tăng số worker và báo vấn đề cần điều phối lại; không tự kết thúc hoặc can thiệp vào worker của tác vụ khác.
   - Worker đang ACTIVE không được nhận thêm câu hỏi thứ hai. Có thể giao đồng thời tối đa **số hàng khác nhau bằng giới hạn worker cho session**; khi một worker hoàn thành và trở lại SLEEPING, mới giao một hàng kế tiếp.
6. **Prime chỉ gửi bốn dòng cho Worker sau khi Prime preflight C:N (không kiểm tra P/Q):** link tab; tọa độ `A1`, `B1`, `A<PARENT_ROW>`, `B<ITEM_ROW>`, `<SPECIAL_NOTE_TITLE_CELL>`, `<SPECIAL_NOTE_VALUE_CELL>`; vùng Knowledge `C<ITEM_ROW>:N<ITEM_ROW>`; đường dẫn `/java-learning/module-generate-agent/worker/STEP_4_WORKER.md`. **P/Q được worker suy ra cùng hàng từ C:N, không thêm dòng giao việc.** Không kèm chỉ dẫn khác, tóm tắt hoặc nội dung Special Note.
7. **Giữ worker độc lập về nội dung:** Prime **không gửi nguyên văn nội dung các ô, đặc biệt là Special Note**, tài liệu STEP trước, đáp án gợi ý, lịch sử hội thoại, cấu trúc bài học, tóm tắt quy định hay câu lệnh thực thi. **Không giải thích thêm kể cả khi định nhắc preflight, giới hạn 30.000, chia ô hoặc readback**; mọi yêu cầu đã nằm trong `worker/STEP_4_WORKER.md`.
8. **Đối với giao NEW_FILL, Prime chỉ preflight vùng Knowledge C:N:** chỉ giao hàng Knowledge trống, không thuộc recovery backlog và không xung đột assignment ledger. **Không cần đọc, xác minh, phân loại nội dung hay quyền sở hữu của P/Q trước khi giao; STEP 4 sử dụng trực tiếp P để ghi QA và Q khi FAIL.** Với **Prime recovery**, áp dụng quy trình kiểm tra C:N và P/Q riêng ở trên. Không truy vấn Protected Ranges/quyền từng ô/người đang mở Sheet. Worker tin vào Prime, không preflight lại, chỉ đọc sáu ô nguồn, ghi C:N, readback, ghi `QA PASS`/`QA FAIL` tại P, Q chỉ nếu FAIL, rồi readback P/Q. Lỗi connector thực tế báo cho Prime.
9. **Prime QA và sửa lỗi chỉ đối với `NEW_FILL` thuộc STEP 4:** sau báo cáo, Prime readback C:N, P/Q và QA nội dung/code/stdout/Special Note. Nếu `P=QA FAIL`, lấy lý do từ Q vào ledger. **Với bài đã ghi Sheet**, sau khi toàn bộ worker hoàn tất Prime sửa các bài mới bị QA FAIL trong phạm vi C:N, không sửa `SKIPPED_EXISTING`/nội dung lịch sử. Sau sửa, Prime QA/readback lại rồi đặt P=`QA PASS`, xóa reason Q của bài đã sửa. Nếu Prime phát hiện FAIL dù worker ghi PASS, Prime đổi P=`QA FAIL`, ghi lý do tại Q và đưa vào hàng đợi sửa. **Với backup chưa khôi phục (kể cả phiên trước), Prime sửa từ cặp file trong temp ngay tại bước recovery nếu QA FAIL**, dùng cặp Prime-approved mới và chỉ ghi Sheet khi QA PASS. Lỗi kỹ thuật cũng phải được xử lý; không chốt STEP khi còn FAIL/BLOCKER.
10. Sau **mỗi báo cáo Worker**, quét và xử lý backlog trong `temp/` **trước khi quyết định giao hàng `PENDING_EMPTY` tiếp theo**. Nếu một Worker báo 429/không xác nhận WRITE, lập journal, tạm dừng giao hàng mới, thu kết quả từ Worker đang ACTIVE rồi Prime tự khôi phục các backup theo thứ tự hàng. Nếu khôi phục gặp 429 tiếp hoặc còn blocker, giữ nguyên backlog và dừng dispatch cho tab; **không chuyển nhiệm vụ sang Worker để tạo lại**. Khi backlog bằng 0 mới tiếp tục hàng trống theo thứ tự. Cuối cùng đợi mọi worker release rồi Prime tổng hợp QA FAIL từ P/Q và YAML fallback để sửa bài NEW_FILL, QA lại đến khi PASS. Không thực hiện STEP khác, không review `SKIPPED_EXISTING`, không commit/push. Báo `TOTAL_MENU_ITEMS`, `SKIPPED_EXISTING`, `NEW_FILL_DONE`, `QA_PASS`, `QA_FAIL`, `PENDING_EMPTY`, **`PENDING_LOCAL_FALLBACK`**, `ACTIVE`, `BLOCKER`, `FAILED`. Nếu còn fallback pending thì giữ nguyên QA P/Q, không xóa bằng chứng lỗi.
11. **Sau khi mọi bài trống được xử lý, mọi worker đã release, tất cả `NEW_FILL` đều QA PASS và `PENDING_LOCAL_FALLBACK=0`**, Prime **xóa sạch giá trị của toàn bộ vùng P20:Q đến hàng cuối cùng của tab** bằng Google Sheets connector (chỉ clear giá trị, không sửa format, notes, validation hoặc cột khác). **Không cần preflight, không kiểm tra từng ô, không phân biệt QA STEP 4 với dữ liệu khác, không lọc theo nội dung/ownership và không yêu cầu readback cleanup.** Nếu thao tác clear thật sự thất bại, báo lỗi công cụ.

### Mẫu tin nhắn Prime gửi cho **một** worker — chỉ tọa độ và file

Thay placeholder bằng **link, tọa độ thực tế và đúng đường dẫn file**. Tin nhắn giao việc **chỉ có bốn dòng dưới đây, không thêm tiêu đề, lời dẫn, chỉ thị, chú giải, quy tắc hoặc bất kỳ nội dung nào khác**:

```text
<LINK_TAB_ĐÃ_XÁC_MINH>
A1, B1, <PARENT_CELL>, <ITEM_CELL>, <SPECIAL_NOTE_TITLE_CELL>, <SPECIAL_NOTE_VALUE_CELL>
<C_ITEM_ROW:N_ITEM_ROW>
/java-learning/module-generate-agent/worker/STEP_4_WORKER.md
```

Hai placeholder Special Note phải là **địa chỉ ô thực tế đã xác minh trên đúng tab**, ví dụ `K2, K3`; không gửi nguyên văn, tóm tắt hay diễn giải nội dung ô. **Giữ nguyên đúng bốn dòng** tin giao việc.

## 3. Quy định dành cho worker nằm **RIÊNG** trong worker/STEP_4_WORKER.md

**Không sao chép tài liệu worker vào file Prime** và không yêu cầu worker đọc đoạn dòng trong `STEP_4.md` như cơ chế marker nội bộ đã loại bỏ ở các STEP cũ. Với STEP 4, **toàn bộ W1–W5 được tách thành file riêng** `/java-learning/module-generate-agent/worker/STEP_4_WORKER.md`:

- `W1`: Một hàng/một lần giao; chỉ sáu ô nguồn gồm bốn ô ngữ cảnh bài và hai ô Special Note, cùng vùng đích của bài.
- `W2`: Soạn **đầy đủ nội dung được giao và áp dụng Special Note nếu có, không tự giới hạn số ký tự khi viết**, một chuỗi README Markdown tự chứa và QA nội dung.
- `W3`: Chia tuần tự từng phần 30.000 ký tự, **phần cuối <30.000 ký tự giữ nguyên một ô**, ghi liên tiếp C→N; giới hạn sức chứa của vùng đích 360.000 ký tự.
- `W4`: Tin vào preflight **chỉ C:N** của Prime; worker không đọc vùng C:N/P/Q trước ghi. Ghi Knowledge C:N, exact readback, ghi QA **nội dung** `QA PASS`/`QA FAIL` tại P và lý do Q chỉ khi FAIL qua Google Sheets connector, rồi readback QA. Nếu Google Sheets không nhận/xác nhận ghi, lưu bản Markdown + YAML QA vào `temp/${SHEET_NAME}/` và readback cục bộ; lỗi 429 không phải QA FAIL. Không cần kiểm tra P/Q trước ghi.
- `W5`: Báo cáo `QA_RESULT`, `QA_STATUS_CELL`, `QA_REASON_CELL` (chỉ FAIL), readback và lỗi thực tế; nếu fallback, báo đường dẫn cả hai file và tình trạng Sheet chưa xác nhận; release ownership rồi SLEEPING.

Prime **phải kiểm tra trực tiếp worker đã tuân thủ W1–W5**, không chấp nhận việc worker chỉ báo `COMPLETED` trong khi nội dung ≤30.000 ký tự bị chia qua nhiều ô hoặc chỉ kiểm tra một phần vùng C:N.

## 4. Báo cáo từ sub-worker và tổng hợp của Prime

Mỗi worker trả về kết quả **chỉ cho một mục cấp 2**:

- `STATUS`: Worker trả `COMPLETED`, `QA_FAILED`, `BLOCKER` hoặc `FAILED`; mọi nhiệm vụ được giao là `MODE=NEW_FILL`. Prime tự phân loại `SKIPPED_EXISTING`, không giao Worker. **Fallback lưu thành công vẫn trả `BLOCKER`, không phải `COMPLETED`.**
- `SHEET`: tên tab và `gid`.
- `SOURCE`: `A1`, `B1`, `<PARENT_CELL>`, `<ITEM_CELL>` đã đọc.
- `SPECIAL_NOTE`: hai tọa độ nhãn/giá trị, xác nhận worker tự đọc trực tiếp cả hai ô, trạng thái ghi chú trống/có nội dung và đã áp dụng hoặc blocker; không cần trích nguyên văn ghi chú.
- `OUTPUT`: các ô thực tế đã ghi (ví dụ `C21:E21`, không vượt `N21`), số ô và **tổng số ký tự** của Markdown gốc; nếu fallback trước khi ghi được thì `OUTPUT_RANGE=NOT_CONFIRMED` và báo hai đường dẫn file.
- `CHARS_PER_CELL`: ký tự thực trong từng ô đã ghi. Nếu `TOTAL_CHARS ≤ 30.000` thì `OUTPUT` **phải chỉ có một ô C**, và `D:N` vẫn trống.
- `PREFLIGHT`: Worker ghi `PRIME_PREFLIGHT=TRUSTED`, không tự kiểm tra lại C:N/P/Q/Protected Ranges/ownership; Prime chỉ giữ bằng chứng preflight vùng Knowledge C:N.
- `READBACK`: `PASS` hoặc `FAIL` — có/không khớp chính xác 100% sau khi ghép.
- `CONTENT_QA` và `QA_RESULT`: Worker chấm chỉ bài mới; QA FAIL **chỉ do chất lượng nội dung**, không do HTTP 429/quyền/connector. Khi Sheet ghi được, ghi chính xác `QA PASS`/`QA FAIL` tại P, lý do cụ thể ở Q chỉ nếu FAIL rồi readback. Khi lỗi ghi, lưu hai trường này trong YAML fallback và báo riêng lỗi Sheet. Prime QA lại bài mới; nếu FAIL thì Prime sửa sau khi worker hoàn tất, **riêng bài fallback sửa trực tiếp trên bản Prime mới trong `temp/` trước khi khôi phục**. Không QA lại bài `SKIPPED_EXISTING`.
- `LOCAL_FALLBACK`: `NOT_NEEDED/SAVED/FAILED`; nếu `SAVED`, có `LOCAL_MD_PATH`, `LOCAL_YML_PATH`, kết quả readback hai file, `SHEET_WRITE=FAILED/UNVERIFIED`, lỗi gốc và `PENDING_LOCAL_FALLBACK`.
- `PRESERVED`: Worker chỉ gửi yêu cầu ghi Sheet tới các ô C:N cần dùng, P và Q chỉ khi QA nội dung FAIL; ngoại lệ ghi cục bộ chỉ là cặp file fallback của bài, Prime kiểm tra việc bảo toàn vùng ngoài phạm vi.
- `DETAILS`: blocker/lỗi thực tế của connector và reason QA ở Q nếu FAIL; không suy đoán ô bị Protected hoặc từ chối vì metadata không được cung cấp.

Prime quản lý hàng đợi theo `ITEM_CELL` trống đã preflight C:N, nhận kết quả, **ưu tiên khôi phục backup ở `temp/` và tạm ngừng dispatch NEW_FILL khi có backlog**, sau đó xử lý mọi QA FAIL nội dung bài mới. Các hàng `SKIPPED_EXISTING` chỉ thống kê, không review; bài fallback phải theo dõi bằng journal để không bị giao tạo lại ở lần chạy sau. Chỉ sau mọi bài mới PASS **và không còn fallback chưa xác nhận trên Sheet**, Prime **clear sạch P20:Q đến hàng cuối tab, không kiểm tra/filter trước khi xóa**. Không tuyên bố hoàn thành khi còn FAIL/BLOCKER/fallback pending hoặc thao tác clear lỗi.

## 5. Phạm vi và điều kiện hoàn thành

- Chỉ generate **Knowledge dạng README Markdown** cho các mục cấp 2 trong Menu, một worker/một mục mỗi lượt, với pool **theo Mode A/B của session** bao gồm cả `ACTIVE` và `SLEEPING`; A=3 mặc định, B=N do user chỉ định, không áp dụng mode của phiên khác.
- Prime xác định **đúng link, A1, B1, tọa độ Menu Cấp 1, tọa độ Menu Cấp 2, hai ô Special Note và ô bắt đầu C**, rồi giao đúng **file `worker/STEP_4_WORKER.md`**. Worker **tự đọc trực tiếp cả hai ô Special Note**, không tự dò nhiệm vụ, không đọc `STEP_4.md` và không dùng context cũ. Chỉ chia qua D:N khi bài thực sự vượt 30.000 ký tự.
- Không sửa Menu A/B, Special Note, Roadmap, header, tab Template, tài liệu source hoặc STEP khác; **Worker được ghi Sheet C:N, P và Q chỉ khi QA nội dung FAIL**, cùng ngoại lệ tạo đúng hai file tại `temp/${SHEET_NAME}/` nếu Google Sheets không thể lưu/xác nhận. Prime chỉ được sửa Knowledge `NEW_FILL` do STEP 4 tạo (gồm backup từ phiên trước đã xác minh nguồn) để khắc phục QA FAIL, rồi **chỉ sau khi hết fallback pending** mới xóa sạch toàn bộ giá trị P/Q từ hàng 20 trở xuống, không cần kiểm tra dữ liệu ở đó. Không commit/push.
- Với bài C:N trống được giao, worker tạo đầy đủ README, ghi/QA/readback và báo P/Q. `QA FAIL` phải có reason tại Q để Prime sửa; `QA PASS` không ghi Q. Các hàng có dữ liệu cũ là `SKIPPED_EXISTING`, không giao. Nếu bài vượt 360.000 ký tự thì blocker, không cắt bài, không lấn cột.
- STEP 4 chỉ hoàn thành khi Prime đã kiểm kê toàn tab, không còn bài trống, mọi `NEW_FILL` sau sửa đều QA PASS, **không còn `PENDING_LOCAL_FALLBACK`**, worker/blocker và **đã clear sạch toàn bộ giá trị P/Q từ hàng 20 tới hàng cuối tab**. `SKIPPED_EXISTING` không phải bài đã review.
- Sau khi mọi bài `NEW_FILL` QA PASS, **mọi fallback được đối chiếu/đồng bộ thực sự** và clear P/Q thành công, Prime xác minh đúng tab/gid/I3, cập nhật/readback `master.json.CURRENT_STEP.VALUE="4"` và online `J3="STEP 4"` theo `rules/PRIME_RULES.md §2`. Không ghi lùi; nếu còn QA FAIL, local fallback pending, lỗi clear hoặc lỗi checkpoint thì BLOCKER.

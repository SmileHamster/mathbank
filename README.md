# 수학 문제은행 + 시험지 자동 생성 시스템

학년·단원·유형·난이도 6축 태그로 문제를 분류하고, 조건만 입력하면 시험지를 자동 생성해 PDF로 출력하는 시스템입니다.

**🔗 배포 링크: http://136.109.229.224**  (체험용 계정: `demo` / 비밀번호는 문의 시 제공, 조회·시험지 생성·PDF 다운로드 가능)

> ⚠️ AI 기능(태그 추천·챗봇·OCR·문제 생성)은 로컬 Ollama(GPU)가 필요해 배포 서버(GCP e2-micro, 958MB RAM)에서는 동작하지 않습니다. 로컬 실행 시에만 확인 가능하며, AI 메뉴는 관리자 계정에만 표시됩니다.

---

## 왜 만들었나

강사 시절 매주 시험지를 만들었습니다. "중2 1학기 일차함수만 모아서 중상 난이도로 20문제" 같은 요구가 반복되는데, 매번 hwp 파일에서 문제를 직접 골라 복붙하고 있었습니다.

그때 자동화하면 되겠다고 생각만 했던 것을 이번에 직접 만들었습니다.

핵심은 태그 체계입니다. 학년·학기·대단원·소단원·유형·난이도라는 6축 분류는 수학교육과정을 직접 이수하고 현장에서 가르쳐본 사람이 아니면 정확하게 설계하기 어려운 구조입니다. 실무의 코드 분류 체계와 원리는 같지만, 도메인 지식의 깊이가 다른 부분이라고 생각합니다.

---

## 스크린샷

| | |
|---|---|
| ![로그인](docs/screenshots/01-login.jpg) 로그인 | ![문제 목록](docs/screenshots/02-problem-list.jpg) 문제 목록 — 6축 태그 필터 |
| ![문제 상세](docs/screenshots/03-problem-detail.jpg) 문제 상세 — KaTeX 수식 렌더링 + 정답/해설 | ![문제 등록](docs/screenshots/04-problem-form-image-upload.jpg) 문제 등록 — 도형/그래프 이미지 첨부 |
| ![시험지 생성](docs/screenshots/05-examsheet-generate.jpg) 시험지 자동 생성 — 조건·난이도 분포 입력 | ![시험지 상세](docs/screenshots/06-examsheet-detail.jpg) 시험지 상세 — PDF 출력 |
| ![학생 통계](docs/screenshots/07-student-stats.jpg) 학생 성적 통계 — Chart.js | |

**AI 기능 (로컬 실행 화면)**

| | |
|---|---|
| ![AI OCR](docs/screenshots/08-ai-ocr.jpg) 이미지 OCR — 직접 만든 문제 이미지에서 한글과 수식 추출 | ![AI 태그 추천](docs/screenshots/09-ai-tags.jpg) 태그 자동 추천 — 추출한 문제의 학년·단원 등을 선택 |
| ![AI 챗봇](docs/screenshots/10-ai-chat.jpg) AI 챗봇 — 문제에 대한 질문에 답변 | ![AI 문제 생성](docs/screenshots/11-ai-generate.jpg) AI 문제 생성 — 검토 후 저장하는 미리보기 화면 |

> AI 결과는 실행할 때마다 달라지며, 학년에 맞지 않거나 정답이 틀릴 수 있습니다. 문제 생성 화면은 여러 결과 중 학년과 정답이 맞는 것을 고른 예시입니다.

---

## 주요 기능

- **문제 관리**: LaTeX 수식(KaTeX 렌더링) + 도형/그래프 이미지 첨부, 6축 태그(학년/학기/대단원/소단원/유형/난이도) 분류
- **다중 태그 + 키워드 검색**: MyBatis 동적 쿼리로 조건 조합
- **시험지 자동 생성**: 학년·학기·단원·난이도 분포(하/중/상 문항 수)를 입력하면 조건에 맞는 문제를 난이도별 문항 수만큼 무작위로 선택한 뒤 순서를 섞음
- **PDF 출력**: 문제지/답안지 분리, 페이지 번호(N/M), 한글 폰트(나눔고딕) 임베딩, 문제 이미지 포함
- **학생 관리 + 응시 기록**: 시험지별 문항 단위로 정답 여부 입력
- **성적 통계**: 전체/단원별/난이도별 정답률을 Chart.js로 시각화
- **권한 분리**: 체험용 계정은 조회·시험지 생성·PDF 다운로드만 가능. 권한이 없는 메뉴와 버튼을 숨기고, 서버에서도 요청을 차단
- **AI 보조 기능 (로컬 Ollama)**
  - 문제 등록 시 문제 본문을 분석해 학년/학기/단원/유형/난이도 태그 자동 추천
  - 문제 상세 화면에서 AI 챗봇에게 질문하면 SSE로 실시간 스트리밍 답변
  - 교재 사진을 올리면 이미지 속 한글 텍스트 + 수식을 OCR로 추출해 LaTeX로 변환(Qwen2.5-VL)
  - 학년/단원/난이도/유형 조건만 입력하면 AI가 문제 초안을 생성 — 미리보기에서 사람이 검토·승인해야 저장됨
- **GCP 배포**: Compute Engine VM 한 대에 앱과 MariaDB 운영, GitHub Actions 수동 실행으로 빌드·배포 (AWS EC2 + RDS에서 이전)

---

## 기술 스택

| 영역 | 기술 |
|---|---|
| Backend | Java 17, Spring Boot 4.x, MyBatis, Spring Security |
| DB | MariaDB (운영은 GCP VM에 직접 설치) |
| Frontend | Thymeleaf + Tailwind CSS |
| 수식 렌더링 | KaTeX |
| PDF 출력 | OpenPDF + 한글 폰트(나눔고딕) 임베딩 |
| 차트 | Chart.js |
| AI | Ollama(로컬) — 텍스트: qwen3:8b, 비전(OCR): qwen2.5vl:7b |
| 인프라 | GCP Compute Engine (e2-micro, Ubuntu 22.04), systemd, GitHub Actions |

**패키지 구조** — 모놀리식으로 구현하되, 도메인 경계는 패키지 수준으로 미리 분리 (추후 MSA 전환 대비)

```
src/main/java/com/mathbank/
  ├── auth/        인증
  ├── problem/     문제·태그
  ├── examsheet/   시험지 생성·PDF
  ├── attempt/     학생·응시·통계
  └── common/      공통 설정·유틸
```

---

## ERD

```mermaid
erDiagram
    MEMBER ||--o{ PROBLEM : creates
    MEMBER ||--o{ EXAM_SHEET : creates
    PROBLEM ||--o{ PROBLEM_TAG : has
    TAG ||--o{ PROBLEM_TAG : has
    TAG ||--o{ EXAM_SHEET : grade
    TAG ||--o{ STUDENT : grade
    PROBLEM ||--o{ EXAM_SHEET_PROBLEM : included_in
    EXAM_SHEET ||--o{ EXAM_SHEET_PROBLEM : contains
    EXAM_SHEET ||--o{ STUDENT_ANSWER : attempted_in
    PROBLEM ||--o{ STUDENT_ANSWER : answered
    STUDENT ||--o{ STUDENT_ANSWER : submits

    MEMBER {
        bigint id PK
        varchar username
        varchar password
        enum role
    }
    PROBLEM {
        bigint id PK
        varchar title
        longtext content
        varchar image_path
        text answer
        longtext explanation
        bigint created_by FK
    }
    TAG {
        bigint id PK
        enum tag_type "GRADE·SEMESTER·UNIT·SUB_UNIT·TYPE·DIFFICULTY"
        varchar tag_value
        int sort_order
    }
    PROBLEM_TAG {
        bigint problem_id PK
        bigint tag_id PK
    }
    EXAM_SHEET {
        bigint id PK
        varchar name
        bigint grade_tag_id FK
        int total_count
        bigint created_by FK
    }
    EXAM_SHEET_PROBLEM {
        bigint exam_sheet_id PK
        bigint problem_id PK
        int sort_order
    }
    STUDENT {
        bigint id PK
        varchar name
        bigint grade_tag_id FK
        varchar memo
    }
    STUDENT_ANSWER {
        bigint id PK
        bigint student_id FK
        bigint exam_sheet_id FK
        bigint problem_id FK
        tinyint is_correct
    }
```

---

## 로컬 실행

```bash
git clone https://github.com/SmileHamster/mathbank.git
cd mathbank

# MariaDB에 스키마 + 태그 데이터 적용
mysql -u root -p mathbank < src/main/resources/sql/schema.sql
# (시드 문제 100여 개를 원하면 추가로)
mysql -u root -p mathbank < src/main/resources/sql/sample_problems.sql
mysql -u root -p mathbank < src/main/resources/sql/sample_problem_tags.sql
mysql -u root -p mathbank < src/main/resources/sql/sample_중2_pdf_test.sql
mysql -u root -p mathbank < src/main/resources/sql/sample_중2_100_problems.sql

./mvnw spring-boot:run
```

`src/main/resources/application.yml`에서 DB 접속 정보를 로컬 환경에 맞게 수정하세요. 기본 포트는 8090이며, 최초 기동 시 `admin` / `admin1234` 계정이 자동 생성됩니다.

---

## 테스트

URL 권한 규칙을 검증하는 테스트 33개를 작성했습니다. 체험용 계정에 허용한 기능, 관리자 전용 기능, 비로그인 접근을 검사하며 DB 없이 실행할 수 있습니다.

```bash
./mvnw -Dtest=SecurityConfigTest test
```

전체 테스트(`./mvnw test`)에는 애플리케이션 실행 테스트가 포함되어 로컬 MariaDB가 필요합니다.

**CI**: `main`에 push하거나 PR을 만들면 GitHub Actions([ci.yml](.github/workflows/ci.yml))가 빌드와 전체 테스트를 실행합니다. 실행할 때마다 빈 MariaDB 컨테이너에 테이블을 만들어 사용하며, 운영 서버에는 접속하지 않습니다.

---

## 배포

Google Cloud Compute Engine VM(`e2-micro`) 한 대에 애플리케이션과 MariaDB를 함께 운영하고, 빌드부터 서버 반영까지의 과정을 GitHub Actions 워크플로([deploy.yml](.github/workflows/deploy.yml))로 구성했습니다.

```mermaid
flowchart LR
    A[수동 실행] --> B[JDK 17 설정<br/>Maven 빌드] --> C[SSH로 VM에<br/>jar 전송] --> D[jar 교체<br/>서비스 재시작] --> E[서비스 상태 확인]
```

- **수동 실행**: 처음에는 `main`에 push하면 자동으로 배포되게 했습니다. 로컬 전용 AI 기능을 개발하면서 코드 push와 서버 배포를 분리하려고, 원할 때 직접 실행하는 방식(`workflow_dispatch`)으로 바꿨습니다.
- **접속 정보 관리**: 서버 주소, 계정, SSH 키는 코드에 적지 않고 GitHub Secrets에 저장합니다.
- **jar 교체**: 새 jar를 다른 이름(`app.jar.new`)으로 먼저 전송하고, 전송이 끝난 뒤에 기존 파일과 교체합니다. 전송에 실패해도 기존 jar는 그대로 남습니다.
- **현재 한계**: CI와 배포는 별도 워크플로라서 CI가 실패해도 배포가 자동으로 막히지 않습니다. 배포할 때는 테스트를 건너뛰고(`-DskipTests`), 재시작 후 서비스가 실행 중인지만 확인하며 HTTP 응답은 확인하지 않습니다.

서버 구성과 설정 방법은 [DEPLOY.md](DEPLOY.md)에 정리했습니다.

> 처음엔 AWS EC2 + RDS로 배포했습니다. AWS 프리티어는 12개월 한정이라, 장기간 켜둘 포트폴리오 프로젝트에는 GCP Always Free 대상 VM이 더 맞다고 판단해 옮겼습니다 (RDS 대신 같은 VM에 MariaDB를 직접 설치).

**배포 과정에서 겪은 문제들**
- RDS가 TLS 연결을 강제(`require_secure_transport=ON`)해서 JDBC URL에 `sslMode=trust` 필요 — GCP 이전 후에는 DB가 로컬(`localhost`)이라 이 문제 자체가 사라짐
- 로컬 개발 DB의 우연한 auto_increment 값(태그 id 76~100 등)을 시드 SQL에 하드코딩해뒀던 게 새 DB에선 FK 에러로 깨짐 → `(tag_type, tag_value)` 조회 기반으로 전환해 환경에 무관하게 동작하도록 수정
- 관리자 계정이 재시작마다 `admin1234`로 초기화되던 로직을 발견 — 최초 1회만 생성하고 초기 비밀번호는 환경변수(`ADMIN_INIT_PASSWORD`)로 주입하도록 수정
- GCP는 인스턴스 생성 시 키페어를 자동으로 안 심어줘서 메타데이터 SSH 키를 직접 등록해야 했는데, OS Login이 켜져있으면 그 키가 통째로 무시됨 — 인스턴스 메타데이터에서 OS Login을 끄고 재부팅해 해결

---

## 기술적 의사결정

| 결정 | 이유 |
|------|------|
| Thymeleaf 선택 | JSP 대비 미래지향적, React 대비 짧은 개발 기간에 적합 |
| OpenPDF 선택 | iText 라이선스 이슈(AGPL) 회피, 한글 폰트 임베딩 지원 |
| KaTeX 선택 | MathJax 대비 가볍고 빠름, 서버 사이드 렌더링 불필요 |
| 태그 6축 설계 | 수학교육과정 분류 체계를 직접 인용, 현장 강사 경험 기반 |
| 모놀리식 선택 | 완성 우선, 도메인 경계는 패키지 수준으로 미리 분리 |
| PDF 수식 렌더링 — 텍스트 치환 선택 | KaTeX는 JS 라이브러리라 JVM에서 직접 실행 불가(브라우저-서버 런타임 경계). `latexToText()` 정규식으로 LaTeX → 유니코드 기호 변환. 대안인 headless Chrome 렌더링은 구현 비용 대비 범위 초과로 판단 |
| 문제 이미지 — 로컬 디스크 저장 | 도형·그래프 등 LaTeX로 표현하기 힘든 그림은 파일 업로드로 첨부. 별도 오브젝트 스토리지 대신 VM 로컬 디스크(영구 디스크라 재부팅에도 보존)로 단순화 |
| 페이지 번호 N/M — 2-pass 방식 | `PdfPageEventHelper.onEndPage()`에서 현재 페이지 기록 + `PdfTemplate` 플레이스홀더 삽입, `onCloseDocument()`에서 전체 페이지 수를 역으로 채움. 순방향 출력만으로는 총 페이지를 미리 알 수 없어 2-pass가 필수 |
| 변경 요청은 기본적으로 관리자만 허용 | 체험용 계정에는 조회와 시험지 생성만 허용. 나중에 등록·수정·삭제 요청(POST 등)이 추가돼도 체험용 계정에 실수로 열리지 않도록 설계 |
| 로컬 Ollama 선택 | 외부 API 비용 없이 프롬프트와 모델을 바꿔가며 실험 가능. 대신 배포 서버(e2-micro)에서는 못 돌리므로 로컬 전용 기능으로 한정 |
| qwen3:8b + `think` 비활성화 | qwen3는 답변 전에 내부 추론(thinking)을 먼저 생성해 첫 글자가 늦게 나옴. 챗봇 응답성을 위해 비활성화. 같은 질문을 1회씩 실행했을 때 전체 응답 시간은 약 15초 → 약 4초(RTX 3050 8GB, 참고용 수치이며 답변 품질은 별도로 비교하지 않음) |
| AI 생성 결과 — 미리보기 승인 필수 | 8B급 모델은 다단계 대수 계산에서 스스로 구한 값을 근거 없이 다른 값으로 바꿔치기하는 등 오답을 낼 수 있음을 실측으로 확인. 자동 저장 대신 사람이 정답·수식을 검토 후 승인해야 저장되도록 설계 |

> 4주 단위 개발 계획, Week별 상세 작업 목록은 [PLANNING.md](PLANNING.md)에서 확인할 수 있습니다.

---

## 다음 계획

같은 도메인을 MSA + eGov 5.0으로 재구성하는 2호 프로젝트를 계획하고 있으며, 그것을 염두에 두고 1호에서도 패키지를 서비스 경계(`auth` / `problem` / `examsheet` / `attempt`) 기준으로 미리 분리해 두었습니다.

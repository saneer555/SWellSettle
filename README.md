**ForwardOS v3.1-FINAL**

_Ultra-Lean Bootstrap Edition - Complete System Design, Pricing & Execution Plan_

Version: 3.1-FINAL  
Date: June 2026  
Status: Integrated Strategic Document - Solo Founder Execution Plan  
Classification: Internal - Merged from v3.0 Orchestrator + v3.1 Competitive Analysis + Feedback Integration

# Table of Contents

- Part 1: Executive Summary & Strategic Positioning
- Part 2: One-Table Application Orchestrator
- Part 3: Tiered Pricing Architecture (\$79 / \$199 / \$449+)
- Part 4: Complete Module System Design
- Part 5: Data Architecture & Database Schema
- Part 6: API Design & Integration Patterns
- Part 7: Security & Compliance Framework
- Part 8: Competitive Intelligence & Market Analysis
- Part 9: 6-Month Execution Roadmap
- Part 10: Financial Model & Unit Economics
- Part 11: Infrastructure & Tech Stack
- Appendix A: Docker Compose Configuration
- Appendix B: Environment Variables
- Appendix C: Glossary

# Part 1: Executive Summary & Strategic Positioning

## 1.1 Vision

ForwardOS is an AI-powered document orchestration platform purpose-built for SMB freight forwarders. Instead of competing with full TMS suites (CargoWise, GoFreight), ForwardOS owns the document layer: reading emails, extracting data with AI, matching trade-lane templates, and generating compliant documents in under 60 seconds.

## 1.2 Target Market

• Solo and small-team freight forwarders (1-10 users)  
• Forwarders who spend hours retyping PDF data into spreadsheets or legacy TMS  
• Teams that need customer-facing document sharing without enterprise complexity  
• Companies angry about CargoWise's per-transaction pricing unpredictability

## 1.3 Positioning Statement

_For solo and small-team freight forwarders (1-8 users) who spend hours downloading email attachments, retyping PDF data into spreadsheets, and chasing document versions, ForwardOS is an AI document orchestration platform that reads your email, extracts data with 90%+ accuracy, matches trade-lane templates, and generates compliant documents in under 60 seconds. Unlike IncoDocs (no AI), Logitude (complex TMS lock-in), or CargoWise (enterprise bloat), we let you keep your existing workflow while automating the worst part - and we cost less than a part-time assistant._

## 1.4 Key Differentiators

• Ultra-lean architecture: One-Table Orchestrator reduces complexity and maintenance burden for a solo founder  
• AI-native from day one: GPT-4o mini + Google Document AI + Tesseract fallback  
• Transparent pricing: No per-transaction fees, no implementation costs, no lock-in  
• Document-centric: Works alongside existing TMS instead of replacing it  
• Share Link + Customer Portal: Customer-facing value without enterprise complexity

# Part 2: One-Table Application Orchestrator

## 2.1 Architectural Philosophy

Instead of complex microservices or multiple state tables, ForwardOS uses a single orchestrator table to manage the entire document lifecycle. This is the core architectural decision that makes solo-founder execution possible.

## 2.2 Blueprint Overview

| Item              | Decision                  | Reason                            |
| ----------------- | ------------------------- | --------------------------------- |
| Orchestrator Type | One-Table Orchestrator    | Ultra-lean, simple, fast to build |
| ---               | ---                       | ---                               |
| Main Table        | document_processing_state | Single source of truth            |
| ---               | ---                       | ---                               |
| Data Format       | JSONB for extracted data  | Flexible and future-proof         |
| ---               | ---                       | ---                               |
| Communication     | REST API + RabbitMQ       | Clean separation                  |
| ---               | ---                       | ---                               |
| Processing Style  | Async (via Workers)       | High performance on single VPS    |
| ---               | ---                       | ---                               |
| Status Management | Centralized in one table  | Easy to track and debug           |
| ---               | ---                       | ---                               |

## 2.3 Database Design (Core Orchestrator Table)

**Table Name: document_processing_state**

CREATE TABLE document_processing_state (  
id BIGSERIAL PRIMARY KEY,  
document_id BIGINT UNIQUE NOT NULL,  
shipment_id BIGINT,  
<br/>\-- Current State  
current_step VARCHAR(50) NOT NULL,  
status VARCHAR(50) NOT NULL,  
<br/>\-- Extracted Data (Flexible)  
extracted_data JSONB,  
confidence_score DECIMAL(5,2),  
<br/>\-- File References  
original_file_url TEXT,  
generated_file_url TEXT,  
<br/>\-- Error & Retry Handling  
error_message TEXT,  
retry_count INT DEFAULT 0,  
last_error_step VARCHAR(50),  
<br/>\-- Timestamps  
started_at TIMESTAMP,  
updated_at TIMESTAMP DEFAULT NOW(),  
completed_at TIMESTAMP,  
<br/>\-- Constraints  
CONSTRAINT chk_status CHECK (  
status IN ('PROCESSING', 'NEEDS_REVIEW', 'COMPLETED', 'FAILED')  
)  
);  
<br/>\-- Indexes for performance  
CREATE INDEX idx_dps_document_id ON document_processing_state(document_id);  
CREATE INDEX idx_dps_status ON document_processing_state(status);  
CREATE INDEX idx_dps_current_step ON document_processing_state(current_step);  
CREATE INDEX idx_dps_shipment ON document_processing_state(shipment_id);  
CREATE INDEX idx_dps_extracted ON document_processing_state USING GIN(extracted_data);

## 2.4 Processing Steps (Enum)

public enum ProcessingStep {  
UPLOADED, // Document received  
OCR, // Optical character recognition  
EXTRACTION, // AI field extraction  
TEMPLATE_MATCHING, // Match to trade lane + carrier template  
DOCUMENT_GENERATION,// JasperReports rendering  
COMPLETED, // Final output ready  
FAILED // Error after max retries  
}

## 2.5 Orchestrator API Endpoints

| #   | Endpoint                             | Method | Description                              |
| --- | ------------------------------------ | ------ | ---------------------------------------- |
| 1   | /api/orchestrator/start              | POST   | Start processing a new document          |
| --- | ---                                  | ---    | ---                                      |
| 2   | /api/orchestrator/state/{documentId} | GET    | Get current state of a document          |
| --- | ---                                  | ---    | ---                                      |
| 3   | /api/orchestrator/update-step        | POST   | Worker updates current step + data       |
| --- | ---                                  | ---    | ---                                      |
| 4   | /api/orchestrator/complete           | POST   | Mark document as completed               |
| --- | ---                                  | ---    | ---                                      |
| 5   | /api/orchestrator/fail               | POST   | Mark document as failed                  |
| --- | ---                                  | ---    | ---                                      |
| 6   | /api/orchestrator/retry              | POST   | Trigger manual retry for failed document |
| --- | ---                                  | ---    | ---                                      |

## 2.6 JSON Response Structure (Standard)

{  
"document_id": 45,  
"shipment_id": 12,  
"current_step": "EXTRACTION",  
"status": "PROCESSING",  
"confidence_score": 87.5,  
"extracted_data": {  
"bl_number": "HLCU123456789",  
"shipper_name": "ABC Trading Ltd",  
"consignee_name": "XYZ Logistics GmbH",  
"gross_weight_kg": 12500,  
"port_of_loading": "Hamburg",  
"port_of_discharge": "Shanghai"  
},  
"original_file_url": "<https://b2.forwardos.com/.../original.pdf>",  
"generated_file_url": null,  
"error_message": null,  
"retry_count": 0,  
"last_error_step": null,  
"started_at": "2026-06-08T18:00:00Z",  
"updated_at": "2026-06-08T19:10:00Z",  
"completed_at": null  
}

## 2.7 Complete Processing Flow

1\. User uploads document  
↓  
2\. Backend creates record in document_processing_state  
(status = PROCESSING, current_step = UPLOADED)  
↓  
3\. Orchestrator pushes job to RabbitMQ  
↓  
4\. Worker processes step-by-step:  
├─ OCR → Update table via API (current_step = OCR)  
├─ AI Extraction → Update table (current_step = EXTRACTION)  
├─ Template Matching → Update table (current_step = TEMPLATE_MATCHING)  
└─ Document Generation → Update table (current_step = DOCUMENT_GENERATION)  
↓  
5\. Final step → Orchestrator marks as COMPLETED  
↓  
6\. Notification sent via Resend  
↓  
7\. Frontend polls or receives SSE/WebSocket update

## 2.8 Error Handling & Retry Strategy

| Situation                         | Action                                 | Max Retries |
| --------------------------------- | -------------------------------------- | ----------- |
| OCR fails (Google Document AI)    | Try Tesseract fallback                 | 2           |
| ---                               | ---                                    | ---         |
| AI Extraction fails (GPT-4o mini) | Retry with same model                  | 2           |
| ---                               | ---                                    | ---         |
| Template not found                | Use generic template + flag for review | -           |
| ---                               | ---                                    | ---         |
| Generation fails (JasperReports)  | Retry once, then flag                  | 1           |
| ---                               | ---                                    | ---         |
| Any step fails 3 times total      | Mark status = FAILED + store error     | -           |
| ---                               | ---                                    | ---         |

## 2.9 Orchestrator Summary

| Area               | Final Decision                       |
| ------------------ | ------------------------------------ |
| Number of Tables   | 1 (document_processing_state)        |
| ---                | ---                                  |
| Data Storage       | JSONB for flexibility                |
| ---                | ---                                  |
| Orchestrator Style | Centralized + API-driven             |
| ---                | ---                                  |
| Processing Model   | Async via RabbitMQ + Virtual Threads |
| ---                | ---                                  |
| API Style          | Simple REST returning JSON           |
| ---                | ---                                  |
| Complexity Level   | Ultra-Lean (Solo Founder Friendly)   |
| ---                | ---                                  |
| Scalability Path   | Can split table later when needed    |
| ---                | ---                                  |

# Part 3: Tiered Pricing Architecture (\$79 / \$199 / \$449+)

## 3.1 Pricing Rationale

The shift from v3.0's \$37/\$99/\$299 to \$79/\$199/\$449+ reflects critical feedback: the previous Starter tier was too low to support AI costs and sustainable unit economics. The new structure balances accessibility with viability.

## 3.2 Final Tier Structure

| **Tier**   | **Monthly** | **Annual** | **Target**                      | **Users** | **Docs/Mo** | **Lanes** | **Inboxes** |
| ---------- | ----------- | ---------- | ------------------------------- | --------- | ----------- | --------- | ----------- |
| Starter    | \$79        | \$790      | Solo + micro-teams (1-2 people) | 2         | 300         | 5         | 1           |
| ---        | ---         | ---        | ---                             | ---       | ---         | ---       | ---         |
| Growth     | \$199       | \$1,990    | Small teams (3-8 people)        | 8         | 1,500       | 15        | 3           |
| ---        | ---         | ---        | ---                             | ---       | ---         | ---       | ---         |
| Enterprise | \$449+      | Custom     | Mid-size, multi-branch          | Unlimited | Unlimited   | Unlimited | Unlimited   |
| ---        | ---         | ---        | ---                             | ---       | ---         | ---       | ---         |

## 3.3 Feature-to-Tier Matrix

| **Feature**             | **Starter (\$79)**      | **Growth (\$199)**     | **Enterprise (\$449+)**    |
| ----------------------- | ----------------------- | ---------------------- | -------------------------- |
| AI Document Extraction  | Tesseract + GPT-4o mini | Google Doc AI + mini   | Google Doc AI + GPT-4o     |
| ---                     | ---                     | ---                    | ---                        |
| Template Matching       | Global library (64)     | \+ 20 custom templates | Unlimited custom           |
| ---                     | ---                     | ---                    | ---                        |
| Shipment + Doc Linking  | Basic 1-to-many         | Advanced many-to-many  | Multi-branch views         |
| ---                     | ---                     | ---                    | ---                        |
| Bulk Upload             | 10 files/batch          | 50 files/batch         | Unlimited                  |
| ---                     | ---                     | ---                    | ---                        |
| Email Auto-Ingestion    | 1 inbox                 | 3 inboxes              | Unlimited + custom domain  |
| ---                     | ---                     | ---                    | ---                        |
| Customer Portal         | Share Link only         | Branded portal         | White-label + SSO          |
| ---                     | ---                     | ---                    | ---                        |
| Analytics Dashboard     | 7-day history           | Unlimited history      | Custom reports             |
| ---                     | ---                     | ---                    | ---                        |
| Role-Based Access       | Admin + Operator        | \+ Reviewer + Viewer   | Custom roles               |
| ---                     | ---                     | ---                    | ---                        |
| Version History         | 30 days                 | 1 year                 | Unlimited archive          |
| ---                     | ---                     | ---                    | ---                        |
| Approval Workflow       | Single-step             | Multi-step (3 levels)  | Conditional + SLA          |
| ---                     | ---                     | ---                    | ---                        |
| Search                  | PostgreSQL LIKE         | Meilisearch full-text  | Meilisearch + cross-branch |
| ---                     | ---                     | ---                    | ---                        |
| API Access              | None                    | Read-only              | Full REST + Webhooks       |
| ---                     | ---                     | ---                    | ---                        |
| Custom Validation Rules | None                    | 10 rules               | Unlimited + Groovy         |
| ---                     | ---                     | ---                    | ---                        |
| Digital Signature       | None                    | Placeholder            | DocuSign integration       |
| ---                     | ---                     | ---                    | ---                        |
| Watermark               | Optional/configurable   | None                   | None                       |
| ---                     | ---                     | ---                    | ---                        |
| PWA Mobile              | Read-only               | Full mobile            | Full + offline sync        |
| ---                     | ---                     | ---                    | ---                        |
| Priority Support        | Email (48h)             | Email + Chat (24h)     | Dedicated Slack            |
| ---                     | ---                     | ---                    | ---                        |
| Onboarding              | Self-service            | Self-service + videos  | Assisted (4h)              |
| ---                     | ---                     | ---                    | ---                        |

## 3.4 Tier Enforcement Strategy

Month 1: Hardcoded tier checks in service layer (2-day implementation).

Month 3: Migrate to database-driven tenant_tiers table when 10+ customers exist.

@Component  
public class SimpleTierGatekeeper {  
<br/>public void checkFeature(String tenantId, String feature) {  
String tier = getTenantTier(tenantId);  
boolean allowed = switch(feature) {  
case "email_ingestion" -> !tier.equals("starter") || countInboxes(tenantId) < 1;  
case "customer_portal" -> !tier.equals("starter");  
case "api_access" -> tier.equals("enterprise") || tier.equals("growth");  
case "custom_validation" -> tier.equals("enterprise") ||  
(tier.equals("growth") && countRules(tenantId) < 10);  
case "white_label" -> tier.equals("enterprise");  
default -> true;  
};  
if (!allowed) throw new TierLimitException("Upgrade required: " + feature);  
}  
<br/>public void checkDocLimit(String tenantId) {  
Tenant t = tenantRepo.findById(tenantId);  
long count = docRepo.countThisPeriod(tenantId);  
int limit = switch(t.getTier()) {  
case "starter" -> 300;  
case "growth" -> 1500;  
case "enterprise" -> Integer.MAX_VALUE;  
default -> 300;  
};  
if (count >= limit) throw new TierLimitException("Document limit reached.");  
}  
<br/>public int getBatchSize(String tier) {  
return switch(tier) {  
case "starter" -> 10;  
case "growth" -> 50;  
case "enterprise" -> 500;  
default -> 10;  
};  
}  
}

# Part 4: Complete Module System Design

## 4.1 System Architecture Overview

┌─────────────────────────────────────────────────────────────┐  
│ Cloudflare │  
│ (DNS, SSL, DDoS Protection, CDN) │  
└─────────────────────────────────────────────────────────────┘  
│  
┌─────────────────────┼─────────────────────┐  
▼ ▼ ▼  
┌──────────┐ ┌──────────┐ ┌──────────┐  
│ Browser │ │ Browser │ │ Browser │  
│(Desktop) │ │(Mobile) │ │ (PWA) │  
│Thymeleaf │ │Thymeleaf │ │Thymeleaf │  
│+ Tailwind│ │+ Tailwind│ │+ Tailwind│  
│+ Alpine │ │+ Alpine │ │+ Alpine │  
└──────────┘ └──────────┘ └──────────┘  
│  
▼ ▼ ▼  
┌─────────────────────────────────────────────────────────────┐  
│ Hostinger KVM 2 VPS (Docker Compose) │  
│ ┌─────────────────────────────────────────────────────────┐ │  
│ │ Spring Boot Application │ │  
│ │ ┌────────┐ ┌────────┐ ┌────────┐ ┌────────┐ │ │  
│ │ │Document│ │Template│ │Document│ │ AI │ │ │  
│ │ │Orchest.│ │Orchest.│ │Generate│ │Marketing│ │ │  
│ │ └────────┘ └────────┘ └────────┘ └────────┘ │ │  
│ │ ┌────────┐ ┌────────┐ ┌────────┐ ┌────────┐ │ │  
│ │ │ Tenant │ │Workflow│ │Analytics│ │ Search │ │ │  
│ │ │ Mgmt │ │ Engine │ │Dashboard│ │ Engine │ │ │  
│ │ └────────┘ └────────┘ └────────┘ └────────┘ │ │  
│ └─────────────────────────────────────────────────────────┘ │  
│ ┌────────┐ ┌────────┐ ┌────────┐ ┌────────┐ │  
│ │RabbitMQ│ │Meilisear│ │Tesserac│ │JasperRe│ │  
│ │ (Queue)│ │ch │ │ht │ │ports │ │  
│ └────────┘ └────────┘ └────────┘ └────────┘ │  
│ ┌────────┐ ┌────────┐ │  
│ │Promethe│ │ Grafana│ │  
│ │us │ │ │ │  
│ └────────┘ └────────┘ │  
└─────────────────────────────────────────────────────────────┘  
│  
┌─────────────────────┼─────────────────────┐  
▼ ▼ ▼  
┌──────────┐ ┌──────────┐ ┌──────────┐  
│ Supabase │ │ Upstash │ │ Backblaze│  
│PostgreSQL│ │ Redis │ │ B2 │  
│(Primary) │ │ (Cache) │ │(Storage) │  
└──────────┘ └──────────┘ └──────────┘  
│ │ │  
▼ ▼ ▼  
┌──────────┐ ┌──────────┐ ┌──────────┐  
│ Google │ │ OpenAI │ │ Groq │  
│ Document │ │ GPT-4o │ │ Llama 3 │  
│ AI │ │ mini │ │ │  
└──────────┘ └──────────┘ └──────────┘

## 4.2 Module 1: Document Orchestrator (Core - All Tiers)

Central coordinator for the entire document lifecycle. Single source of truth via One-Table design.

| **Component**           | **Class/Service**      | **Responsibility**                           |
| ----------------------- | ---------------------- | -------------------------------------------- |
| Orchestrator Controller | OrchestratorController | REST API endpoints for state management      |
| ---                     | ---                    | ---                                          |
| Document State Service  | DocumentStateService   | CRUD operations on document_processing_state |
| ---                     | ---                    | ---                                          |
| Step Transition Service | StepTransitionService  | Validates and executes step transitions      |
| ---                     | ---                    | ---                                          |
| RabbitMQ Publisher      | RabbitMQPublisher      | Sends async jobs to worker queues            |
| ---                     | ---                    | ---                                          |
| Retry Manager           | RetryManager           | Handles retry logic with exponential backoff |
| ---                     | ---                    | ---                                          |
| Event Emitter           | EventEmitter           | Publishes state changes for notifications    |
| ---                     | ---                    | ---                                          |

State Machine:

UPLOADED ──► OCR ──► EXTRACTION ──► TEMPLATE_MATCHING ──► DOCUMENT_GENERATION ──► COMPLETED  
│ │ │ │ │  
└─────────┴───────────┴──────────────────┴──────────────────────┘  
(on failure, retry 2x then FAILED)

## 4.3 Module 2: AI Document Understanding (Tiered)

Classify, extract, and score confidence for all incoming documents.

| **Pipeline Step**  | **Technology**                 | **Input**                        | **Output**                          | **Cost**      |
| ------------------ | ------------------------------ | -------------------------------- | ----------------------------------- | ------------- |
| Classification     | GPT-4o mini                    | Document image/text              | B/L, Invoice, Packing List, Unknown | \$0.01/doc    |
| ---                | ---                            | ---                              | ---                                 | ---           |
| OCR Primary        | Google Document AI             | Preprocessed PDF/image           | Structured key-value pairs          | \$0.0015/page |
| ---                | ---                            | ---                              | ---                                 | ---           |
| OCR Fallback       | Tesseract                      | Same document                    | Raw text + bounding boxes           | \$0           |
| ---                | ---                            | ---                              | ---                                 | ---           |
| Field Mapping      | Custom heuristic + GPT-4o mini | OCR output + template schema     | Mapped fields with confidence       | \$0.02/doc    |
| ---                | ---                            | ---                              | ---                                 | ---           |
| Confidence Scoring | Custom algorithm               | Mapped fields                    | Field-level 0-100%, Document avg    | \$0           |
| ---                | ---                            | ---                              | ---                                 | ---           |
| Validation         | Spring Boot rules engine       | Extracted fields + shipment data | Pass / Fail / Warning               | \$0           |
| ---                | ---                            | ---                              | ---                                 | ---           |

Tiered AI Cost Control:

• Starter: Tesseract for all OCR, GPT-4o mini for classification/extraction (~\$9/mo for 300 docs)

• Growth: Google Document AI primary, Tesseract fallback, GPT-4o mini (~\$45/mo for 1,500 docs)

• Enterprise: Google Document AI + GPT-4o for highest accuracy (~\$90-150/mo variable)

## 4.4 Module 3: Template Orchestration

Match documents to trade-lane + carrier templates, apply validation rules, prepare for generation.

| **Component**     | **Technology**                     | **Responsibility**                                                |
| ----------------- | ---------------------------------- | ----------------------------------------------------------------- |
| Template Library  | PostgreSQL + JasperReports         | Store 64 template combinations (4 lanes × 4 carriers × 4 docs)    |
| ---               | ---                                | ---                                                               |
| Template Matcher  | Spring Boot                        | Match by lane + carrier + document type. Fallback to generic.     |
| ---               | ---                                | ---                                                               |
| Rule Engine       | Spring Boot (Drols optional)       | Apply validation rules (HS code format, weight limits, Incoterms) |
| ---               | ---                                | ---                                                               |
| Cross-Reference   | PostgreSQL                         | Match extracted data against existing shipment records            |
| ---               | ---                                | ---                                                               |
| Template Builder  | JasperReports Studio + GPT-4o mini | AI-generated template skeletons from carrier PDFs                 |
| ---               | ---                                | ---                                                               |
| Community Builder | Thymeleaf UI                       | Power users clone/modify templates. Founder reviews.              |
| ---               | ---                                | ---                                                               |

## 4.5 Module 4: Document Generation (Tiered)

Render templates into final output formats with tiered watermark policy.

| **Component**     | **Technology** | **Input**                   | **Output / Notes**                                    |
| ----------------- | -------------- | --------------------------- | ----------------------------------------------------- |
| Template Renderer | JasperReports  | Template + mapped data      | PDF / Word / XML (Enterprise)                         |
| ---               | ---            | ---                         | ---                                                   |
| Digital Signature | iText / PDFBox | Unsigned PDF                | PDF with signature placeholder (Enterprise: DocuSign) |
| ---               | ---            | ---                         | ---                                                   |
| Output Router     | Spring Boot    | Generated document          | Backblaze B2 + email + in-app (Async via RabbitMQ)    |
| ---               | ---            | ---                         | ---                                                   |
| Version Control   | PostgreSQL     | Document + template version | Audit trail for compliance                            |
| ---               | ---            | ---                         | ---                                                   |

Watermark Policy:

• Starter: Optional 'Powered by ForwardOS' watermark (user-configurable, toggle in settings)

• Growth+: No watermark

public byte\[\] generatePdf(Document doc, String tenantId) {  
String tier = getTier(tenantId);  
byte\[\] pdf = jasperReportsService.render(doc);  
if (tier.equals("starter") && isWatermarkEnabled(tenantId)) {  
pdf = pdfBoxService.addWatermark(pdf, "Powered by ForwardOS");  
}  
return pdf;  
}

## 4.6 Module 5: Workflow & Approval (Tiered)

Manage human-in-the-loop review, approval chains, and exception handling.

| **Component**       | **Technology**            | **Responsibility**                                                      |
| ------------------- | ------------------------- | ----------------------------------------------------------------------- |
| Review Queue        | PostgreSQL + RabbitMQ     | Route documents by confidence (>90% auto, 70-90% highlight, <70% blank) |
| ---                 | ---                       | ---                                                                     |
| Approval Workflow   | Spring Boot State Machine | Multi-step approval: reviewer → approver → final signatory              |
| ---                 | ---                       | ---                                                                     |
| Exception Handler   | Spring Boot + GPT-4o mini | Auto-suggest corrections for validation failures                        |
| ---                 | ---                       | ---                                                                     |
| Notification Engine | Resend + in-app           | Email + push for approval requests, SLA breaches                        |
| ---                 | ---                       | ---                                                                     |
| Audit Log           | PostgreSQL                | Immutable log of all actions for compliance                             |
| ---                 | ---                       | ---                                                                     |

Tiered Approval Flows:

• Starter: Single-step (Operator → Done)

• Growth: Multi-step (Operator → Reviewer → Approver)

• Enterprise: Conditional routing (e.g., 'If value > \$50K, route to CFO')

## 4.7 Module 6: Customer Portal & Share Link (Tiered)

Customer-facing document access without enterprise complexity.

**Share Link (Starter - replaces full portal):**

• One-click magic link generated per shipment or document

• No login required. Read-only view of shipment status + document list

• Expires in 7 days (configurable)

• URL: <https://forwardos.com/s/{token}>

**Full Portal (Growth+):**

• Branded login page at portal.forwardos.com/{tenant-slug}

• Customer users table with passwords or magic links

• Full shipment history, document download, status tracking

• Enterprise: Custom domain (docs.yourcompany.com), SSO via SAML

@Controller  
public class ShareLinkController {  
<br/>@GetMapping("/s/{token}")  
public String viewShareLink(@PathVariable String token, Model model) {  
ShareLink link = shareLinkRepo.findByToken(token)  
.orElseThrow(() -> new NotFoundException());  
<br/>if (link.getExpiresAt().isBefore(Instant.now())) {  
return "share/expired";  
}  
<br/>link.setViewCount(link.getViewCount() + 1);  
shareLinkRepo.save(link);  
<br/>Shipment shipment = shipmentRepo.findById(link.getShipmentId());  
model.addAttribute("shipment", shipment);  
model.addAttribute("documents", docRepo.findByShipmentId(shipment.getId()));  
model.addAttribute("branding", brandingRepo.findByTenantId(shipment.getTenantId()));  
<br/>return "share/shipment-view";  
}  
}

## 4.8 Module 7: Analytics Dashboard (Tiered)

Help users see value. 'You processed 47 documents this week, saving 3.9 hours' is a powerful retention tool.

| **Component**      | **Technology**               | **Responsibility**                                                               |
| ------------------ | ---------------------------- | -------------------------------------------------------------------------------- |
| Metrics Aggregator | Spring Boot + PostgreSQL     | Nightly job aggregates from document_processing_state                            |
| ---                | ---                          | ---                                                                              |
| Analytics Table    | PostgreSQL (analytics_daily) | tenant_id, date, docs_processed, docs_failed, avg_confidence, time_saved_minutes |
| ---                | ---                          | ---                                                                              |
| Dashboard UI       | Thymeleaf + Chart.js (CDN)   | Visual charts: documents over time, error trends, time saved                     |
| ---                | ---                          | ---                                                                              |
| API Endpoints      | Spring Boot REST             | GET /analytics/overview, GET /analytics/trends, GET /analytics/time-saved        |
| ---                | ---                          | ---                                                                              |

Tiered Analytics:

• Starter: 7-day rolling window, basic metrics only

• Growth: Unlimited history, time-saved calculator, CSV export

• Enterprise: Custom date ranges, per-lane/carrier breakdown, scheduled email reports

@Component  
public class AnalyticsAggregator {  
<br/>@Scheduled(cron = "0 0 2 \* \* ?") // 2 AM daily  
public void aggregateDaily() {  
List&lt;Tenant&gt; tenants = tenantRepo.findAll();  
for (Tenant t : tenants) {  
LocalDate yesterday = LocalDate.now().minusDays(1);  
int processed = docStateRepo.countProcessedByTenantAndDate(t.getId(), yesterday);  
int failed = docStateRepo.countFailedByTenantAndDate(t.getId(), yesterday);  
double avgConfidence = docStateRepo.avgConfidenceByTenantAndDate(t.getId(), yesterday);  
<br/>// Time saved: 5 minutes per document vs manual retyping  
int timeSavedMinutes = processed \* 5;  
<br/>analyticsRepo.saveOrUpdate(t.getId(), yesterday, processed, failed, avgConfidence, timeSavedMinutes);  
}  
}  
}

## 4.9 Module 8: Email Auto-Ingestion (All Tiers, Limited)

Major change from v3.0: Email ingestion now available in Starter (1 inbox). This is the #1 daily value driver.

| **Tier**   | **Inboxes** | **Polling Interval** | **Features**                                       |
| ---------- | ----------- | -------------------- | -------------------------------------------------- |
| Starter    | 1           | 10 minutes           | Keyword filter, auto-link by reference             |
| ---        | ---         | ---                  | ---                                                |
| Growth     | 3           | 5 minutes            | \+ Sender whitelist, auto-create shipment          |
| ---        | ---         | ---                  | ---                                                |
| Enterprise | Unlimited   | 2 minutes            | \+ Custom domain, thread tracking, bounce handling |
| ---        | ---         | ---                  | ---                                                |

@Service  
public class EmailIngestionService {  
<br/>@Scheduled(fixedRate = 600000) // 10 minutes for Starter  
public void pollAllInboxes() {  
List&lt;EmailInbox&gt; inboxes = inboxRepo.findAllActive();  
for (EmailInbox inbox : inboxes) {  
int limit = getInboxLimit(inbox.getTenantId());  
long current = inboxRepo.countByTenantId(inbox.getTenantId());  
if (current > limit) continue;  
pollInbox(inbox);  
}  
}  
<br/>private void pollInbox(EmailInbox inbox) {  
Properties props = new Properties();  
props.setProperty("mail.store.protocol", "imaps");  
Session session = Session.getInstance(props, null);  
Store store = session.getStore();  
store.connect(inbox.getImapHost(), inbox.getImapUsername(), decrypt(inbox.getImapPassword()));  
<br/>Folder inboxFolder = store.getFolder("INBOX");  
inboxFolder.open(Folder.READ_WRITE);  
<br/>SearchTerm term = new OrTerm(  
new SubjectTerm("B/L"),  
new OrTerm(  
new SubjectTerm("Bill of Lading"),  
new OrTerm(new SubjectTerm("Invoice"), new SubjectTerm("Packing List"))  
)  
);  
<br/>Message\[\] messages = inboxFolder.search(term);  
for (Message msg : messages) {  
processMessage(msg, inbox);  
msg.setFlag(Flags.Flag.DELETED, true);  
}  
<br/>inboxFolder.close(true);  
store.close();  
}  
}

## 4.10 Module 9: Search + Filters (Tiered)

• Starter: PostgreSQL LIKE queries on documents.original_filename, shipments.reference_no, document_processing_state.extracted_data (jsonb text search)

• Growth+: Meilisearch self-hosted. Full-text across all fields.

Why delay Meilisearch for Starter? PostgreSQL LIKE with proper indexes handles 1,000 documents easily. A Starter user won't hit search performance issues for 6+ months.

## 4.11 Module 10: Tenant & Billing Management

Stripe integration with tier lifecycle management.

@RestController  
public class StripeWebhookController {  
<br/>@PostMapping("/webhooks/stripe")  
public ResponseEntity&lt;String&gt; handleWebhook(@RequestBody String payload,  
@RequestHeader("Stripe-Signature") String sig) {  
Event event = Webhook.constructEvent(payload, sig, webhookSecret);  
<br/>switch (event.getType()) {  
case "customer.subscription.created":  
case "customer.subscription.updated":  
Subscription sub = (Subscription) event.getDataObjectDeserializer().getObject();  
updateTenantTier(sub);  
break;  
case "invoice.payment_failed":  
markTenantOverdue(sub); // Grace period: 3 days  
break;  
}  
return ResponseEntity.ok("Received");  
}  
}

# Part 5: Data Architecture & Database Schema

## 5.1 Complete PostgreSQL Schema (v3.1-FINAL)

PostgreSQL 15+ with JSONB, RLS, and Full-Text Search. Supabase Pro tier recommended.

\-- ============================================================  
\-- FORWARDOS v3.1-FINAL --- COMPLETE DATABASE SCHEMA  
\-- PostgreSQL 15+ with JSONB, RLS  
\-- ============================================================  
<br/>\-- ============================================  
\-- 1. TENANTS (Multi-tenancy root)  
\-- ============================================  
CREATE TABLE tenants (  
id UUID PRIMARY KEY DEFAULT gen_random_uuid(),  
name VARCHAR(255) NOT NULL,  
slug VARCHAR(100) UNIQUE NOT NULL,  
tier VARCHAR(50) DEFAULT 'starter',  
stripe_customer_id VARCHAR(255),  
stripe_subscription_id VARCHAR(255),  
settings JSONB DEFAULT '{}',  
lane_rules JSONB DEFAULT '{}',  
referral_code VARCHAR(50) UNIQUE,  
created_at TIMESTAMP WITH TIME ZONE DEFAULT NOW(),  
updated_at TIMESTAMP WITH TIME ZONE DEFAULT NOW()  
);  
<br/>CREATE INDEX idx_tenants_slug ON tenants(slug);  
CREATE INDEX idx_tenants_created ON tenants(created_at);  
<br/>\-- ============================================  
\-- 2. USERS (Authentication & Authorization)  
\-- ============================================  
CREATE TABLE users (  
id UUID PRIMARY KEY DEFAULT gen_random_uuid(),  
tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,  
email VARCHAR(255) NOT NULL,  
password_hash VARCHAR(255) NOT NULL,  
role VARCHAR(50) NOT NULL DEFAULT 'operator',  
first_name VARCHAR(100),  
last_name VARCHAR(100),  
last_login TIMESTAMP WITH TIME ZONE,  
created_at TIMESTAMP WITH TIME ZONE DEFAULT NOW(),  
updated_at TIMESTAMP WITH TIME ZONE DEFAULT NOW(),  
UNIQUE(tenant_id, email)  
);  
<br/>CREATE INDEX idx_users_tenant ON users(tenant_id);  
CREATE INDEX idx_users_email ON users(email);  
CREATE INDEX idx_users_role ON users(role);  
<br/>\-- ============================================  
\-- 3. CUSTOMER USERS (Growth+ Portal)  
\-- ============================================  
CREATE TABLE customer_users (  
id UUID PRIMARY KEY DEFAULT gen_random_uuid(),  
tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,  
email VARCHAR(255) NOT NULL,  
name VARCHAR(255),  
password_hash VARCHAR(255),  
magic_link_token VARCHAR(255),  
token_expiry TIMESTAMP WITH TIME ZONE,  
is_active BOOLEAN DEFAULT TRUE,  
created_at TIMESTAMP WITH TIME ZONE DEFAULT NOW(),  
UNIQUE(tenant_id, email)  
);  
<br/>CREATE INDEX idx_customer_users_tenant ON customer_users(tenant_id);  
<br/>\-- ============================================  
\-- 4. TIER ENFORCEMENT  
\-- ============================================  
CREATE TABLE tenant_tiers (  
tenant_id UUID PRIMARY KEY REFERENCES tenants(id) ON DELETE CASCADE,  
tier VARCHAR(50) NOT NULL DEFAULT 'starter',  
doc_limit INT DEFAULT 300,  
user_limit INT DEFAULT 2,  
lane_limit INT DEFAULT 5,  
inbox_limit INT DEFAULT 1,  
batch_size_limit INT DEFAULT 10,  
custom_template_limit INT DEFAULT 0,  
validation_rule_limit INT DEFAULT 0,  
features_enabled JSONB DEFAULT '{}',  
usage_docs_this_period INT DEFAULT 0,  
usage_users_current INT DEFAULT 0,  
current_period_start TIMESTAMP WITH TIME ZONE,  
current_period_end TIMESTAMP WITH TIME ZONE,  
updated_at TIMESTAMP WITH TIME ZONE DEFAULT NOW()  
);  
<br/>CREATE INDEX idx_tenant_tiers_tier ON tenant_tiers(tier);  
<br/>\-- ============================================  
\-- 5. SHIPMENTS  
\-- ============================================  
CREATE TABLE shipments (  
id UUID PRIMARY KEY DEFAULT gen_random_uuid(),  
tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,  
reference_no VARCHAR(100) NOT NULL,  
origin VARCHAR(100) NOT NULL,  
destination VARCHAR(100) NOT NULL,  
carrier VARCHAR(100),  
vessel VARCHAR(100),  
voyage VARCHAR(50),  
etd DATE,  
eta DATE,  
status VARCHAR(50) DEFAULT 'draft',  
metadata JSONB DEFAULT '{}',  
created_at TIMESTAMP WITH TIME ZONE DEFAULT NOW(),  
updated_at TIMESTAMP WITH TIME ZONE DEFAULT NOW(),  
UNIQUE(tenant_id, reference_no)  
);  
<br/>CREATE INDEX idx_shipments_tenant ON shipments(tenant_id);  
CREATE INDEX idx_shipments_status ON shipments(status);  
CREATE INDEX idx_shipments_reference ON shipments(reference_no);  
CREATE INDEX idx_shipments_created ON shipments(created_at);  
<br/>\-- ============================================  
\-- 6. DOCUMENTS  
\-- ============================================  
CREATE TABLE documents (  
id UUID PRIMARY KEY DEFAULT gen_random_uuid(),  
tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,  
shipment_id UUID REFERENCES shipments(id) ON DELETE SET NULL,  
type VARCHAR(50) NOT NULL,  
status VARCHAR(50) DEFAULT 'received',  
original_filename VARCHAR(255),  
storage_path VARCHAR(500),  
created_at TIMESTAMP WITH TIME ZONE DEFAULT NOW(),  
updated_at TIMESTAMP WITH TIME ZONE DEFAULT NOW()  
);  
<br/>CREATE INDEX idx_documents_tenant ON documents(tenant_id);  
CREATE INDEX idx_documents_shipment ON documents(shipment_id);  
CREATE INDEX idx_documents_status ON documents(status);  
CREATE INDEX idx_documents_type ON documents(type);  
<br/>\-- ============================================  
\-- 7. DOCUMENT PROCESSING STATE (One-Table Orchestrator)  
\-- ============================================  
CREATE TABLE document_processing_state (  
id BIGSERIAL PRIMARY KEY,  
document_id UUID NOT NULL REFERENCES documents(id) ON DELETE CASCADE,  
shipment_id UUID REFERENCES shipments(id) ON DELETE SET NULL,  
current_step VARCHAR(50) NOT NULL DEFAULT 'UPLOADED',  
status VARCHAR(50) NOT NULL DEFAULT 'PROCESSING',  
extracted_data JSONB DEFAULT '{}',  
confidence_score DECIMAL(5,2),  
original_file_url TEXT,  
generated_file_url TEXT,  
error_message TEXT,  
retry_count INT DEFAULT 0,  
last_error_step VARCHAR(50),  
started_at TIMESTAMP WITH TIME ZONE DEFAULT NOW(),  
updated_at TIMESTAMP WITH TIME ZONE DEFAULT NOW(),  
completed_at TIMESTAMP WITH TIME ZONE,  
CONSTRAINT chk_dps_status CHECK (  
status IN ('PROCESSING', 'NEEDS_REVIEW', 'COMPLETED', 'FAILED')  
),  
CONSTRAINT chk_dps_step CHECK (  
current_step IN ('UPLOADED', 'OCR', 'EXTRACTION', 'TEMPLATE_MATCHING',  
'DOCUMENT_GENERATION', 'COMPLETED', 'FAILED')  
)  
);  
<br/>CREATE INDEX idx_dps_document ON document_processing_state(document_id);  
CREATE INDEX idx_dps_status ON document_processing_state(status);  
CREATE INDEX idx_dps_step ON document_processing_state(current_step);  
CREATE INDEX idx_dps_shipment ON document_processing_state(shipment_id);  
CREATE INDEX idx_dps_extracted ON document_processing_state USING GIN(extracted_data);  
<br/>\-- ============================================  
\-- 8. TEMPLATES  
\-- ============================================  
CREATE TABLE templates (  
id UUID PRIMARY KEY DEFAULT gen_random_uuid(),  
tenant_id UUID REFERENCES tenants(id) ON DELETE CASCADE,  
name VARCHAR(255) NOT NULL,  
lane VARCHAR(100) NOT NULL,  
carrier VARCHAR(100) NOT NULL,  
doc_type VARCHAR(50) NOT NULL,  
jasper_template TEXT NOT NULL,  
rules JSONB DEFAULT '{}',  
is_global BOOLEAN DEFAULT FALSE,  
is_custom BOOLEAN DEFAULT FALSE,  
is_approved BOOLEAN DEFAULT FALSE,  
created_by UUID REFERENCES users(id),  
created_at TIMESTAMP WITH TIME ZONE DEFAULT NOW(),  
updated_at TIMESTAMP WITH TIME ZONE DEFAULT NOW()  
);  
<br/>CREATE INDEX idx_templates_lane ON templates(lane, carrier, doc_type);  
CREATE INDEX idx_templates_tenant ON templates(tenant_id);  
CREATE INDEX idx_templates_global ON templates(is_global);  
<br/>\-- ============================================  
\-- 9. VALIDATION RULES  
\-- ============================================  
CREATE TABLE validation_rules (  
id UUID PRIMARY KEY DEFAULT gen_random_uuid(),  
tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,  
field_name VARCHAR(100) NOT NULL,  
rule_type VARCHAR(50) NOT NULL,  
rule_value TEXT,  
error_message TEXT,  
is_active BOOLEAN DEFAULT TRUE,  
created_at TIMESTAMP WITH TIME ZONE DEFAULT NOW(),  
updated_at TIMESTAMP WITH TIME ZONE DEFAULT NOW()  
);  
<br/>CREATE INDEX idx_validation_rules_tenant ON validation_rules(tenant_id);  
<br/>\-- ============================================  
\-- 10. ANALYTICS DAILY  
\-- ============================================  
CREATE TABLE analytics_daily (  
id BIGSERIAL PRIMARY KEY,  
tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,  
date DATE NOT NULL,  
docs_processed INT DEFAULT 0,  
docs_failed INT DEFAULT 0,  
docs_needs_review INT DEFAULT 0,  
avg_confidence DECIMAL(5,2),  
avg_processing_time_seconds INT,  
time_saved_minutes INT DEFAULT 0,  
UNIQUE(tenant_id, date)  
);  
<br/>CREATE INDEX idx_analytics_tenant_date ON analytics_daily(tenant_id, date);  
<br/>\-- ============================================  
\-- 11. EMAIL INBOXES  
\-- ============================================  
CREATE TABLE email_inboxes (  
id UUID PRIMARY KEY DEFAULT gen_random_uuid(),  
tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,  
email_address VARCHAR(255) NOT NULL,  
display_name VARCHAR(255),  
imap_host VARCHAR(255),  
imap_port INT DEFAULT 993,  
imap_username VARCHAR(255),  
imap_password_encrypted TEXT,  
last_poll TIMESTAMP WITH TIME ZONE,  
is_active BOOLEAN DEFAULT TRUE,  
created_at TIMESTAMP WITH TIME ZONE DEFAULT NOW()  
);  
<br/>CREATE INDEX idx_email_inboxes_tenant ON email_inboxes(tenant_id);  
<br/>\-- ============================================  
\-- 12. EMAIL INGESTION LOGS  
\-- ============================================  
CREATE TABLE email_ingestion_logs (  
id UUID PRIMARY KEY DEFAULT gen_random_uuid(),  
tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,  
inbox_id UUID REFERENCES email_inboxes(id),  
message_id VARCHAR(500),  
subject TEXT,  
sender VARCHAR(255),  
attachments_count INT DEFAULT 0,  
documents_created INT DEFAULT 0,  
matched_shipment_id UUID,  
status VARCHAR(50) DEFAULT 'processed',  
error_message TEXT,  
created_at TIMESTAMP WITH TIME ZONE DEFAULT NOW()  
);  
<br/>CREATE INDEX idx_email_logs_tenant ON email_ingestion_logs(tenant_id);  
<br/>\-- ============================================  
\-- 13. SHARE LINKS (Starter alternative to portal)  
\-- ============================================  
CREATE TABLE share_links (  
id UUID PRIMARY KEY DEFAULT gen_random_uuid(),  
tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,  
shipment_id UUID REFERENCES shipments(id) ON DELETE CASCADE,  
document_id UUID REFERENCES documents(id) ON DELETE CASCADE,  
token VARCHAR(255) UNIQUE NOT NULL,  
expires_at TIMESTAMP WITH TIME ZONE,  
view_count INT DEFAULT 0,  
created_by UUID REFERENCES users(id),  
created_at TIMESTAMP WITH TIME ZONE DEFAULT NOW()  
);  
<br/>CREATE INDEX idx_share_links_token ON share_links(token);  
<br/>\-- ============================================  
\-- 14. PORTAL BRANDING  
\-- ============================================  
CREATE TABLE portal_branding (  
tenant_id UUID PRIMARY KEY REFERENCES tenants(id) ON DELETE CASCADE,  
logo_url TEXT,  
primary_color VARCHAR(7) DEFAULT '#2563EB',  
company_name VARCHAR(255),  
custom_domain VARCHAR(255),  
ssl_verified BOOLEAN DEFAULT FALSE,  
updated_at TIMESTAMP WITH TIME ZONE DEFAULT NOW()  
);  
<br/>\-- ============================================  
\-- 15. EXTRACTION LOGS (AI Audit)  
\-- ============================================  
CREATE TABLE extraction_logs (  
id UUID PRIMARY KEY DEFAULT gen_random_uuid(),  
document_id UUID NOT NULL REFERENCES documents(id) ON DELETE CASCADE,  
ocr_provider VARCHAR(100) NOT NULL,  
confidence DECIMAL(5,2),  
raw_output JSONB DEFAULT '{}',  
error_message TEXT,  
processing_time_ms INT,  
created_at TIMESTAMP WITH TIME ZONE DEFAULT NOW()  
);  
<br/>CREATE INDEX idx_extraction_logs_document ON extraction_logs(document_id);  
CREATE INDEX idx_extraction_logs_created ON extraction_logs(created_at);  
<br/>\-- ============================================  
\-- 16. AUDIT LOGS (Compliance)  
\-- ============================================  
CREATE TABLE audit_logs (  
id UUID PRIMARY KEY DEFAULT gen_random_uuid(),  
tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,  
user_id UUID REFERENCES users(id) ON DELETE SET NULL,  
action VARCHAR(100) NOT NULL,  
entity_type VARCHAR(100) NOT NULL,  
entity_id UUID,  
changes JSONB DEFAULT '{}',  
ip_address INET,  
user_agent TEXT,  
created_at TIMESTAMP WITH TIME ZONE DEFAULT NOW()  
);  
<br/>CREATE INDEX idx_audit_logs_tenant ON audit_logs(tenant_id);  
CREATE INDEX idx_audit_logs_created ON audit_logs(created_at);  
CREATE INDEX idx_audit_logs_entity ON audit_logs(entity_type, entity_id);  
<br/>\-- ============================================  
\-- 17. REFERRALS (Growth Engine)  
\-- ============================================  
CREATE TABLE referrals (  
id UUID PRIMARY KEY DEFAULT gen_random_uuid(),  
referrer_tenant_id UUID NOT NULL REFERENCES tenants(id) ON DELETE CASCADE,  
referee_tenant_id UUID REFERENCES tenants(id) ON DELETE SET NULL,  
referral_code VARCHAR(50) UNIQUE NOT NULL,  
status VARCHAR(50) DEFAULT 'pending',  
credit_amount DECIMAL(10,2) DEFAULT 100.00,  
created_at TIMESTAMP WITH TIME ZONE DEFAULT NOW(),  
converted_at TIMESTAMP WITH TIME ZONE  
);  
<br/>CREATE INDEX idx_referrals_referrer ON referrals(referrer_tenant_id);  
CREATE INDEX idx_referrals_code ON referrals(referral_code);  
<br/>\-- ============================================  
\-- ROW LEVEL SECURITY (RLS) POLICIES  
\-- ============================================  
ALTER TABLE tenants ENABLE ROW LEVEL SECURITY;  
ALTER TABLE users ENABLE ROW LEVEL SECURITY;  
ALTER TABLE shipments ENABLE ROW LEVEL SECURITY;  
ALTER TABLE documents ENABLE ROW LEVEL SECURITY;  
ALTER TABLE document_processing_state ENABLE ROW LEVEL SECURITY;  
ALTER TABLE customer_users ENABLE ROW LEVEL SECURITY;  
ALTER TABLE email_inboxes ENABLE ROW LEVEL SECURITY;  
ALTER TABLE share_links ENABLE ROW LEVEL SECURITY;  
ALTER TABLE templates ENABLE ROW LEVEL SECURITY;  
ALTER TABLE validation_rules ENABLE ROW LEVEL SECURITY;  
ALTER TABLE analytics_daily ENABLE ROW LEVEL SECURITY;  
ALTER TABLE audit_logs ENABLE ROW LEVEL SECURITY;  
ALTER TABLE referrals ENABLE ROW LEVEL SECURITY;  
<br/>CREATE POLICY tenant_isolation ON tenants FOR ALL USING (  
id = current_setting('app.current_tenant')::UUID  
);  
<br/>CREATE POLICY user_isolation ON users FOR ALL USING (  
tenant_id = current_setting('app.current_tenant')::UUID  
);  
<br/>CREATE POLICY shipment_isolation ON shipments FOR ALL USING (  
tenant_id = current_setting('app.current_tenant')::UUID  
);  
<br/>CREATE POLICY doc_isolation ON documents FOR ALL USING (  
tenant_id = current_setting('app.current_tenant')::UUID  
);  
<br/>CREATE POLICY dps_isolation ON document_processing_state FOR ALL USING (  
document_id IN (SELECT id FROM documents WHERE tenant_id = current_setting('app.current_tenant')::UUID)  
);

# Part 6: API Design & Integration Patterns

## 6.1 REST API Design (All Tiers)

Base URL: <https://api.forwardos.com/v1> | Authentication: Bearer JWT | Rate Limiting: Upstash Redis

| **Method** | **Endpoint**              | **Description**                   | **Auth**    | **Rate Limit** |
| ---------- | ------------------------- | --------------------------------- | ----------- | -------------- |
| POST       | /auth/login               | User authentication               | No          | 10/min         |
| ---        | ---                       | ---                               | ---         | ---            |
| POST       | /auth/register            | Tenant registration               | No          | 5/min          |
| ---        | ---                       | ---                               | ---         | ---            |
| GET        | /dashboard                | Shipment overview (Thymeleaf)     | Yes         | 100/min        |
| ---        | ---                       | ---                               | ---         | ---            |
| GET        | /shipments                | List shipments with filters       | Yes         | 100/min        |
| ---        | ---                       | ---                               | ---         | ---            |
| POST       | /shipments                | Create new shipment               | Yes         | 50/min         |
| ---        | ---                       | ---                               | ---         | ---            |
| GET        | /shipments/{id}           | Shipment detail + linked docs     | Yes         | 100/min        |
| ---        | ---                       | ---                               | ---         | ---            |
| GET        | /shipments/{id}/documents | All documents for shipment        | Yes         | 100/min        |
| ---        | ---                       | ---                               | ---         | ---            |
| GET        | /documents                | List documents with filters       | Yes         | 100/min        |
| ---        | ---                       | ---                               | ---         | ---            |
| POST       | /documents/upload         | Upload PDF/image (single or bulk) | Yes         | 20/min         |
| ---        | ---                       | ---                               | ---         | ---            |
| GET        | /documents/{id}           | Document detail + extraction      | Yes         | 100/min        |
| ---        | ---                       | ---                               | ---         | ---            |
| POST       | /documents/{id}/approve   | Approve for generation            | Yes         | 50/min         |
| ---        | ---                       | ---                               | ---         | ---            |
| POST       | /documents/{id}/generate  | Trigger generation                | Yes         | 20/min         |
| ---        | ---                       | ---                               | ---         | ---            |
| GET        | /templates                | Template library                  | Yes         | 100/min        |
| ---        | ---                       | ---                               | ---         | ---            |
| POST       | /templates/{id}/clone     | Clone for customization           | Yes         | 20/min         |
| ---        | ---                       | ---                               | ---         | ---            |
| GET        | /analytics                | Usage analytics                   | Yes (Admin) | 50/min         |
| ---        | ---                       | ---                               | ---         | ---            |
| GET        | /search                   | Global search                     | Yes         | 100/min        |
| ---        | ---                       | ---                               | ---         | ---            |
| GET        | /settings                 | Tenant settings                   | Yes (Admin) | 50/min         |
| ---        | ---                       | ---                               | ---         | ---            |
| POST       | /webhooks                 | Register webhook                  | Yes (Admin) | 10/min         |
| ---        | ---                       | ---                               | ---         | ---            |

## 6.2 Orchestrator API Endpoints

| **Method** | **Endpoint**                  | **Description**  | **Request Body**                              |
| ---------- | ----------------------------- | ---------------- | --------------------------------------------- |
| POST       | /api/orchestrator/start       | Start processing | {documentId, shipmentId}                      |
| ---        | ---                           | ---              | ---                                           |
| GET        | /api/orchestrator/state/{id}  | Get state        | -                                             |
| ---        | ---                           | ---              | ---                                           |
| POST       | /api/orchestrator/update-step | Update step      | {documentId, step, extractedData, confidence} |
| ---        | ---                           | ---              | ---                                           |
| POST       | /api/orchestrator/complete    | Mark completed   | {documentId, generatedFileUrl}                |
| ---        | ---                           | ---              | ---                                           |
| POST       | /api/orchestrator/fail        | Mark failed      | {documentId, errorMessage, lastErrorStep}     |
| ---        | ---                           | ---              | ---                                           |
| POST       | /api/orchestrator/retry       | Manual retry     | {documentId}                                  |
| ---        | ---                           | ---              | ---                                           |

## 6.3 External API Integrations

| **Service**        | **API**                   | **Usage**                   | **Rate Limit**   | **Fallback**     |
| ------------------ | ------------------------- | --------------------------- | ---------------- | ---------------- |
| Google Document AI | documentai.googleapis.com | OCR extraction              | 1K pages/mo free | Tesseract        |
| ---                | ---                       | ---                         | ---              | ---              |
| OpenAI GPT-4o mini | api.openai.com            | Classification, suggestions | Tier-based       | Groq             |
| ---                | ---                       | ---                         | ---              | ---              |
| Groq               | api.groq.com              | Marketing content           | High (cheap)     | GPT-4o mini      |
| ---                | ---                       | ---                         | ---              | ---              |
| Backblaze B2       | api.backblazeb2.com       | Document storage            | 10GB free        | MinIO            |
| ---                | ---                       | ---                         | ---              | ---              |
| Resend             | api.resend.com            | Transactional emails        | 3K/mo free       | SMTP relay       |
| ---                | ---                       | ---                         | ---              | ---              |
| Stripe             | api.stripe.com            | Billing                     | Usage-based      | Manual invoicing |
| ---                | ---                       | ---                         | ---              | ---              |
| Supabase           | api.supabase.io           | Database                    | 2M req/mo free   | Self-hosted PG   |
| ---                | ---                       | ---                         | ---              | ---              |

# Part 7: Security & Compliance Framework

## 7.1 Security Architecture (5 Layers)

| **Layer**            | **Technology**                         | **Purpose**                                                 |
| -------------------- | -------------------------------------- | ----------------------------------------------------------- |
| Edge Security        | Cloudflare (DNS + SSL + DDoS + WAF)    | DDoS protection, SSL termination, bot detection             |
| ---                  | ---                                    | ---                                                         |
| Network Security     | Hostinger Firewall + Cloudflare Access | IP whitelisting, port restriction (443 only)                |
| ---                  | ---                                    | ---                                                         |
| Application Security | Spring Security + JWT                  | Authentication, authorization, CSRF protection              |
| ---                  | ---                                    | ---                                                         |
| Data Security        | PostgreSQL SSL + AES-256 + RLS         | Encryption at rest, encryption in transit, tenant isolation |
| ---                  | ---                                    | ---                                                         |
| Operational Security | Prometheus + Grafana + UptimeRobot     | Monitoring, alerting, intrusion detection                   |
| ---                  | ---                                    | ---                                                         |

## 7.2 Compliance Roadmap

| **Milestone**                    | **When**          | **Cost**     | **Status** |
| -------------------------------- | ----------------- | ------------ | ---------- |
| Terms of Service + Liability Cap | Day 1             | \$500        | CRITICAL   |
| ---                              | ---               | ---          | ---        |
| E&O Insurance (\$1M)             | Day 1             | \$2K-5K/year | CRITICAL   |
| ---                              | ---               | ---          | ---        |
| GDPR Data Processing Agreement   | Day 1             | \$0          | Day 1      |
| ---                              | ---               | ---          | ---        |
| SOC 2 Type I                     | Month 6-9         | \$8K-30K     | Planned    |
| ---                              | ---               | ---          | ---        |
| SOC 2 Type II                    | Month 12-15       | \$15K-50K    | Planned    |
| ---                              | ---               | ---          | ---        |
| Penetration Testing              | Month 6, annually | \$3K-8K      | Planned    |
| ---                              | ---               | ---          | ---        |

## 7.3 Day 1 Compliance Checklist

Before first customer:

☐ Terms of Service with liability cap (\$10K or 12-month fees)

☐ E&O Insurance: \$1M coverage, \$2K-5K/year

☐ Accuracy SLA: "Best effort extraction. Human review required."

☐ GDPR Data Processing Agreement (Article 28)

☐ Privacy Policy compliant with GDPR/CCPA

☐ Incident Response Plan (1-pager)

**Cost: \$2.5K-5.5K one-time. Not optional. Survival.**

# Part 8: Competitive Intelligence & Market Analysis

## 8.1 Competitor Research Summary (2026)

**IncoDocs**

• Price: ~\$18/month | Target: SMB exporters (NOT freight forwarders)

• Features: Export document creation, quotes, invoices, digital signatures. Cloud-based templates.

• AI: None. Manual template-based generation.

• Gap vs. ForwardOS: No AI extraction, no shipment linking, not built for forwarder workflows.

**Logitude World**

• Price: Starting at ~\$75/month | Target: SMB to mid-market freight forwarders

• Features: Full lifecycle freight forwarding, Document AI, workflow engine, customer digital portal, API library, multi-mode support.

• AI: Document AI for OCR and extraction.

• Gap vs. ForwardOS: Has true customer portal and full TMS. Closest direct competitor.

**GoFreight**

• Price: Per-user subscription (custom-quoted) | Target: Forwarders and NVOCCs

• Features: Full forwarder workflow, GoNexus Email Intake, AI document extraction, carrier/customs integrations, REST API.

• Implementation: 4-8 weeks

• Gap vs. ForwardOS: End-to-end operations with built-in accounting and customs filing.

**CargoWise One**

• Price: Per-transaction Value Pack model. ~\$19.95 per import container. Implementation \$200K-\$2M+

• Target: Large global enterprises (200+ employees)

• Features: 216+ modules, deep customs compliance, multi-currency/multi-lingual.

• Gap vs. ForwardOS: Enterprise depth you cannot match. BUT 2025 pricing change creates SMB anger = opportunity.

**Linbis**

• Price: Startup ~\$150/mo (1 user), Premium ~\$299/mo (3 users)

• Features: Freight management, CRM, WMS, order management, QuickBooks sync.

• Gap vs. ForwardOS: Full ERP with accounting at higher price point.

**Magaya**

• Price: ~\$3,000+/month | Target: Mid-market forwarders needing WMS

• Features: Inventory, WMS, integrated accounting, customer portal.

• Gap vs. ForwardOS: Strong WMS and accounting. Much heavier and expensive.

**NuevaFlo**

• Price: ~\$130/month (5 users included)

• Features: Quotes-to-shipment flow, OFAC screening, invoicing, SSO, role-based access.

• Gap vs. ForwardOS: Modern UI, fast onboarding, built-in compliance screening.

## 8.2 Feature Comparison Table

| **Feature**            | **IncoDocs** | **Logitude World** | **GoFreight**   | **CargoWise One** | **Linbis**    | **ForwardOS v3.1**          |
| ---------------------- | ------------ | ------------------ | --------------- | ----------------- | ------------- | --------------------------- |
| AI Document Extraction | None         | Document AI        | GoNexus Hub     | Advanced (Ace AI) | Limited       | GPT-4o mini + Google Doc AI |
| ---                    | ---          | ---                | ---             | ---               | ---           | ---                         |
| Template Automation    | Manual       | Auto-apply         | Built-in        | Deep engine       | Standard      | JasperReports + AI matching |
| ---                    | ---          | ---                | ---             | ---               | ---           | ---                         |
| Shipment Management    | None         | Full TMS           | Full TMS        | Enterprise TMS    | Full ERP      | Document-centric linking    |
| ---                    | ---          | ---                | ---             | ---               | ---           | ---                         |
| Analytics & Reporting  | Basic        | Dashboards         | KPI dashboard   | Advanced          | Dynamic       | Tiered (7-day → Custom)     |
| ---                    | ---          | ---                | ---             | ---               | ---           | ---                         |
| Bulk Operations        | None         | Limited            | Bulk processing | Enterprise        | Some          | 10 → 50 → Unlimited         |
| ---                    | ---          | ---                | ---             | ---               | ---           | ---                         |
| Email Auto-Ingestion   | None         | Limited            | GoNexus Intake  | Some              | No            | 1 → 3 → Unlimited inboxes   |
| ---                    | ---          | ---                | ---             | ---               | ---           | ---                         |
| Customer Portal        | None         | Digital portal     | Portal          | Portal            | Client portal | Share Link → White-label    |
| ---                    | ---          | ---                | ---             | ---               | ---           | ---                         |
| Ease of Use            | High         | High (4.64/5)      | High (4.8/5)    | Low               | Medium        | High (intended)             |
| ---                    | ---          | ---                | ---             | ---               | ---           | ---                         |
| Pricing & Value        | \$18/mo      | \$75/mo            | Per-user        | Per-transaction   | \$150-299/mo  | \$79 / \$199 / \$449+       |
| ---                    | ---          | ---                | ---             | ---               | ---           | ---                         |
| Implementation         | Days         | Weeks              | 4-8 weeks       | 6-12 months       | Weeks         | Days (intended)             |
| ---                    | ---          | ---                | ---             | ---               | ---           | ---                         |

## 8.3 Competitive Battlecards

**vs. IncoDocs (\$18/mo):**

• ForwardOS: AI reads emails, extracts data, auto-fills templates.

• IncoDocs: Manual copy-paste. No AI. No shipment linking.

• Pitch: "For \$61 more, you get 10 hours back per week."

**vs. Logitude World (\$75+/user):**

• ForwardOS: \$79 flat for 2 users. AI-native. 5-minute setup.

• Logitude: Per-user pricing. Complex TMS. Steeper learning curve.

• Pitch: "Use ForwardOS for documents, keep Logitude for operations if you must. We cost less and work faster."

**vs. GoFreight (custom \$):**

• ForwardOS: Transparent pricing. Document-first. No lock-in.

• GoFreight: Full TMS required. Custom quotes. 4-8 week implementation.

• Pitch: "GoFreight is great if you want to replace your entire system. ForwardOS is great if you just want to stop retyping PDFs."

**vs. CargoWise One (per-transaction):**

• ForwardOS: Predictable subscription. No implementation fees.

• CargoWise: Unpredictable costs. \$200K+ implementation. Built for 200+ people.

• Pitch: "You're not a multinational. You don't need 216 modules. You need documents done right."

# Part 9: 6-Month Execution Roadmap

## 9.1 Monthly Milestones

| **Month** | **Focus**                                 | **Tier Impact** | **Key Deliverables**                                                                                                      | **Founder Hrs/Wk** | **Milestone Gate**                      |
| --------- | ----------------------------------------- | --------------- | ------------------------------------------------------------------------------------------------------------------------- | ------------------ | --------------------------------------- |
| 1         | Foundation + Billing                      | All             | Stripe integration, hardcoded tier checks, One-Table Orchestrator, Tesseract OCR, basic Thymeleaf UI, \$79 Starter launch | 50                 | 1 pilot customer                        |
| ---       | ---                                       | ---             | ---                                                                                                                       | ---                | ---                                     |
| 2         | Shipment Linking + Share Link + RBAC      | All             | Shipment-centric UI, document linking, Share Link generation, Spring Security roles, invite flows                         | 45                 | 3 customers                             |
| ---       | ---                                       | ---             | ---                                                                                                                       | ---                | ---                                     |
| 3         | Email Ingestion + Bulk Upload + Analytics | All             | 1 inbox email polling, bulk upload (10/50), analytics dashboard (7-day/unlimited), nightly aggregation job                | 50                 | 5 customers, email >50% of docs         |
| ---       | ---                                       | ---             | ---                                                                                                                       | ---                | ---                                     |
| 4         | Growth Tier Launch                        | Growth          | \$199 Growth tier, customer portal (branded), Meilisearch search, multi-step approval, 3 email inboxes                    | 50                 | 2 Growth upsells                        |
| ---       | ---                                       | ---             | ---                                                                                                                       | ---                | ---                                     |
| 5         | API + Validation + Templates              | Growth+         | Read-only API, custom validation rules (10 rules), template cloning (20 custom), webhook infrastructure                   | 45                 | 1 Enterprise pilot                      |
| ---       | ---                                       | ---             | ---                                                                                                                       | ---                | ---                                     |
| 6         | Enterprise Foundation                     | Enterprise      | \$449 Enterprise, custom domain (CNAME), white-label portal, unlimited custom templates, audit export, SSO architecture   | 50                 | 10 total paying customers, \$1,200+ MRR |
| ---       | ---                                       | ---             | ---                                                                                                                       | ---                | ---                                     |

## 9.2 Top 6 Missing Features (Prioritized)

| **Rank** | **Feature**                                     | **Priority** | **When**  | **Solo Founder Effort**             |
| -------- | ----------------------------------------------- | ------------ | --------- | ----------------------------------- |
| 1        | Shipment + Document Linking                     | Critical     | Month 1-2 | Low (schema ready, UI only)         |
| ---      | ---                                             | ---          | ---       | ---                                 |
| 2        | Role-Based Access Control                       | Critical     | Month 2   | Low (Spring Security)               |
| ---      | ---                                             | ---          | ---       | ---                                 |
| 3        | Share Link (Starter) / Customer Portal (Growth) | Critical     | Month 2-3 | Medium (new UI layer)               |
| ---      | ---                                             | ---          | ---       | ---                                 |
| 4        | Email Auto-Ingestion (1 inbox)                  | High         | Month 3   | Medium (JavaMail IMAP)              |
| ---      | ---                                             | ---          | ---       | ---                                 |
| 5        | Bulk Upload + Batch Processing                  | High         | Month 3   | Medium (Multipart + RabbitMQ)       |
| ---      | ---                                             | ---          | ---       | ---                                 |
| 6        | Basic Analytics Dashboard                       | High         | Month 3   | Medium (Chart.js + aggregation job) |
| ---      | ---                                             | ---          | ---       | ---                                 |

## 9.3 What to Delay

• Custom Validation Rules (Month 5): Nice for stickiness, but not a competitive blocker for initial pilots.

• Version History (Month 3+): Compliance need, but early SMBs rarely audit initially.

• Search + Filters (Month 3+): Meilisearch is ready, but PostgreSQL LIKE suffices for first 10 customers.

• Mobile PWA (Month 5-6): Desktop is where freight docs are processed. Responsive web is enough for now.

• Digital Signatures: Partially supported; full DocuSign integration waits until Enterprise tier demand.

• Full TMS features (quoting, booking, rate management): CargoWise and GoFreight spent years on this. Stay document-centric.

• Customs filing (AES/ISF/AMS): Regulatory complexity too high for bootstrap solo founder.

• Real-time carrier EDI: Requires expensive carrier contracts. Focus on document output.

# Part 10: Financial Model & Unit Economics

## 10.1 Unit Economics by Tier

| **Tier**   | **Price** | **AI COGS** | **Infra Share** | **Gross Margin** |
| ---------- | --------- | ----------- | --------------- | ---------------- |
| Starter    | \$79      | \$12        | \$8             | 75%              |
| ---        | ---       | ---         | ---             | ---              |
| Growth     | \$199     | \$45        | \$12            | 71%              |
| ---        | ---       | ---         | ---             | ---              |
| Enterprise | \$449     | \$90        | \$15            | 77%              |
| ---        | ---       | ---         | ---             | ---              |

## 10.2 12-Month Projection (Conservative)

| **Month** | **Customers** | **Starter** | **Growth** | **Enterprise** | **MRR**  | **Annual Run Rate** |
| --------- | ------------- | ----------- | ---------- | -------------- | -------- | ------------------- |
| 1         | 1             | 1           | 0          | 0              | \$79     | \$948               |
| ---       | ---           | ---         | ---        | ---            | ---      | ---                 |
| 2         | 3             | 3           | 0          | 0              | \$237    | \$2,844             |
| ---       | ---           | ---         | ---        | ---            | ---      | ---                 |
| 3         | 6             | 5           | 1          | 0              | \$594    | \$7,128             |
| ---       | ---           | ---         | ---        | ---            | ---      | ---                 |
| 4         | 10            | 7           | 3          | 0              | \$1,151  | \$13,812            |
| ---       | ---           | ---         | ---        | ---            | ---      | ---                 |
| 5         | 14            | 9           | 5          | 0              | \$1,706  | \$20,472            |
| ---       | ---           | ---         | ---        | ---            | ---      | ---                 |
| 6         | 20            | 12          | 7          | 1              | \$2,395  | \$28,740            |
| ---       | ---           | ---         | ---        | ---            | ---      | ---                 |
| 7         | 28            | 16          | 10         | 2              | \$3,462  | \$41,544            |
| ---       | ---           | ---         | ---        | ---            | ---      | ---                 |
| 8         | 38            | 21          | 14         | 3              | \$4,794  | \$57,528            |
| ---       | ---           | ---         | ---        | ---            | ---      | ---                 |
| 9         | 50            | 27          | 19         | 4              | \$6,410  | \$76,920            |
| ---       | ---           | ---         | ---        | ---            | ---      | ---                 |
| 10        | 62            | 33          | 24         | 5              | \$8,025  | \$96,300            |
| ---       | ---           | ---         | ---        | ---            | ---      | ---                 |
| 11        | 74            | 39          | 29         | 6              | \$9,641  | \$115,692           |
| ---       | ---           | ---         | ---        | ---            | ---      | ---                 |
| 12        | 88            | 46          | 35         | 7              | \$11,506 | \$138,072           |
| ---       | ---           | ---         | ---        | ---            | ---      | ---                 |

Month 12 MRR: ~\$11,500 | Year 1 Revenue: ~\$83,000 (blended monthly + annual upfront)

## 10.3 Cash Flow Model

| **Phase**    | **Customers** | **MRR**        | **Costs** | **Net Cash**          | **Founder Salary** |
| ------------ | ------------- | -------------- | --------- | --------------------- | ------------------ |
| Months 1-3   | 0-6           | \$0-594        | \$75      | \-\$75 to +\$519      | \$0                |
| ---          | ---           | ---            | ---       | ---                   | ---                |
| Months 4-6   | 10-20         | \$1,151-2,395  | \$100     | +\$1,051 to +\$2,295  | \$0                |
| ---          | ---           | ---            | ---       | ---                   | ---                |
| Months 7-9   | 28-50         | \$3,462-6,410  | \$125     | +\$3,337 to +\$6,285  | \$1,000/mo         |
| ---          | ---           | ---            | ---       | ---                   | ---                |
| Months 10-12 | 62-88         | \$8,025-11,506 | \$175     | +\$7,850 to +\$11,331 | \$2,000/mo         |
| ---          | ---           | ---            | ---       | ---                   | ---                |

**Key Rule: Founder takes \$0 salary until Month 7 or \$3,000 MRR, whichever comes first.**

# Part 11: Infrastructure & Tech Stack

## 11.1 Complete Tech Stack Table

| **#** | **Layer**       | **Technology**                        | **Monthly Cost** |
| ----- | --------------- | ------------------------------------- | ---------------- |
| 1     | Server          | Hostinger KVM 2 VPS (2 vCPU, 8GB RAM) | \$9-15           |
| ---   | ---             | ---                                   | ---              |
| 2     | Database        | Supabase PostgreSQL Pro               | \$25             |
| ---   | ---             | ---                                   | ---              |
| 3     | Cache           | Upstash Redis                         | \$0              |
| ---   | ---             | ---                                   | ---              |
| 4     | Queue           | RabbitMQ (self-hosted)                | \$0              |
| ---   | ---             | ---                                   | ---              |
| 5     | Search          | Meilisearch (self-hosted)             | \$0              |
| ---   | ---             | ---                                   | ---              |
| 6     | Storage         | Backblaze B2                          | \$0-3            |
| ---   | ---             | ---                                   | ---              |
| 7     | Frontend        | Thymeleaf + Tailwind + Alpine.js      | \$0              |
| ---   | ---             | ---                                   | ---              |
| 8     | OCR Primary     | Google Document AI                    | \$0-8            |
| ---   | ---             | ---                                   | ---              |
| 9     | OCR Fallback    | Tesseract (self-hosted)               | \$0              |
| ---   | ---             | ---                                   | ---              |
| 10    | AI Product      | OpenAI GPT-4o mini                    | \$8-20           |
| ---   | ---             | ---                                   | ---              |
| 11    | AI Marketing    | Groq (Llama 3.3)                      | \$5-10           |
| ---   | ---             | ---                                   | ---              |
| 12    | AI Support      | GPT-4o mini                           | \$2-5            |
| ---   | ---             | ---                                   | ---              |
| 13    | Email           | Resend                                | \$0              |
| ---   | ---             | ---                                   | ---              |
| 14    | Domain          | Namecheap + Cloudflare                | \$1              |
| ---   | ---             | ---                                   | ---              |
| 15    | Monitoring      | UptimeRobot + Prometheus + Grafana    | \$0              |
| ---   | ---             | ---                                   | ---              |
| 16    | CI/CD           | GitHub Actions                        | \$0              |
| ---   | ---             | ---                                   | ---              |
| 17    | Payments        | Stripe                                | Usage only       |
| ---   | ---             | ---                                   | ---              |
| 18    | Containers      | Docker + Docker Compose               | \$0              |
| ---   | ---             | ---                                   | ---              |
| 19    | Documents       | JasperReports (self-hosted)           | \$0              |
| ---   | ---             | ---                                   | ---              |
|       | **TOTAL FIXED** | **Bootstrap phase (Months 1-6)**      | **\$59-68**      |
| ---   | ---             | ---                                   | ---              |

Variable AI Costs: Paid from MRR, not founder pocket. Starter uses Tesseract to keep AI costs near zero.

## 11.2 Budget Impact Analysis

The \$75/month budget covers fixed infrastructure only. AI costs are variable COGS paid from revenue.

• Starter at 300 docs/mo: Tesseract (free) + GPT-4o mini classification = ~\$9/mo. Gross margin: 88%.

• Growth at 1,500 docs/mo: Google Document AI + GPT-4o mini = ~\$45/mo. Gross margin: 77%.

• Enterprise: Variable based on volume. Custom pricing absorbs AI costs.

# Appendix A: Docker Compose Configuration

version: '3.8'  
<br/>services:  
app:  
image: forwardos-app:latest  
build: .  
ports:  
\- "8080:8080"  
environment:  
\- SPRING_PROFILES_ACTIVE=prod  
\- DB_URL=\${SUPABASE_DB_URL}  
\- REDIS_URL=\${UPSTASH_REDIS_URL}  
\- B2_KEY_ID=\${BACKBLAZE_KEY_ID}  
\- B2_APP_KEY=\${BACKBLAZE_APP_KEY}  
\- OPENAI_API_KEY=\${OPENAI_API_KEY}  
\- GROQ_API_KEY=\${GROQ_API_KEY}  
\- RESEND_API_KEY=\${RESEND_API_KEY}  
\- RABBITMQ_HOST=rabbitmq  
\- MEILISEARCH_URL=<http://meilisearch:7700>  
depends_on:  
\- rabbitmq  
\- meilisearch  
\- tesseract  
\- jasperreports  
\- prometheus  
restart: unless-stopped  
deploy:  
resources:  
limits:  
memory: 2G  
reservations:  
memory: 1G  
<br/>rabbitmq:  
image: rabbitmq:3-management-alpine  
ports:  
\- "5672:5672"  
\- "15672:15672"  
environment:  
\- RABBITMQ_DEFAULT_USER=\${RABBITMQ_USER}  
\- RABBITMQ_DEFAULT_PASS=\${RABBITMQ_PASS}  
volumes:  
\- rabbitmq_data:/var/lib/rabbitmq  
restart: unless-stopped  
deploy:  
resources:  
limits:  
memory: 512M  
<br/>meilisearch:  
image: getmeili/meilisearch:v1.7  
ports:  
\- "7700:7700"  
environment:  
\- MEILI_MASTER_KEY=\${MEILI_MASTER_KEY}  
volumes:  
\- meilisearch_data:/meili_data  
restart: unless-stopped  
deploy:  
resources:  
limits:  
memory: 512M  
<br/>tesseract:  
image: tesseractshadow/tesseract4re:latest  
volumes:  
\- tesseract_data:/usr/share/tesseract-ocr/4.00/tessdata  
restart: unless-stopped  
deploy:  
resources:  
limits:  
memory: 256M  
<br/>jasperreports:  
image: forwardos-jasper:latest  
build: ./jasper  
ports:  
\- "8081:8080"  
volumes:  
\- jasper_templates:/opt/jasper/templates  
restart: unless-stopped  
deploy:  
resources:  
limits:  
memory: 1G  
<br/>prometheus:  
image: prom/prometheus:latest  
ports:  
\- "9090:9090"  
volumes:  
\- ./prometheus.yml:/etc/prometheus/prometheus.yml  
\- prometheus_data:/prometheus  
restart: unless-stopped  
deploy:  
resources:  
limits:  
memory: 256M  
<br/>grafana:  
image: grafana/grafana:latest  
ports:  
\- "3000:3000"  
environment:  
\- GF_SECURITY_ADMIN_PASSWORD=\${GRAFANA_PASS}  
volumes:  
\- grafana_data:/var/lib/grafana  
restart: unless-stopped  
deploy:  
resources:  
limits:  
memory: 256M  
<br/>volumes:  
rabbitmq_data:  
meilisearch_data:  
tesseract_data:  
jasper_templates:  
prometheus_data:  
grafana_data:

# Appendix B: Environment Variables

\# ============================================  
\# ForwardOS v3.1-FINAL --- Environment Configuration  
\# ============================================  
<br/>\# --- Server ---  
SERVER*PORT=8080  
SPRING_PROFILES_ACTIVE=prod  
<br/>\# --- Database (Supabase) ---  
SUPABASE_DB_URL=jdbc:postgresql://db.\[PROJECT_REF\].supabase.co:5432/postgres  
SUPABASE_DB_USER=postgres  
SUPABASE_DB_PASSWORD=\[YOUR_SUPABASE_PASSWORD\]  
<br/>\# --- Cache (Upstash Redis) ---  
UPSTASH_REDIS_URL=rediss://default:\[PASSWORD\]@\[HOST\]:\[PORT\]  
<br/>\# --- Message Queue (RabbitMQ) ---  
RABBITMQ_HOST=rabbitmq  
RABBITMQ_PORT=5672  
RABBITMQ_USER=forwardos  
RABBITMQ_PASS=\[GENERATE_STRONG_PASSWORD\]  
<br/>\# --- Search (Meilisearch) ---  
MEILISEARCH_URL=<http://meilisearch:7700>  
MEILI_MASTER_KEY=\[GENERATE_STRONG_KEY\]  
<br/>\# --- Storage (Backblaze B2) ---  
BACKBLAZE_KEY_ID=\[YOUR_KEY_ID\]  
BACKBLAZE_APP_KEY=\[YOUR_APP_KEY\]  
BACKBLAZE_BUCKET_NAME=forwardos-documents  
<br/>\# --- OCR (Google Document AI) ---  
GOOGLE_DOCUMENT_AI_PROJECT_ID=\[YOUR_GCP_PROJECT\]  
GOOGLE_APPLICATION_CREDENTIALS=/path/to/service-account.json  
<br/>\# --- AI --- Core Product (OpenAI) ---  
OPENAI_API_KEY=sk-\[YOUR_OPENAI_KEY\]  
OPENAI_MODEL=gpt-4o-mini  
OPENAI_MODEL_ENTERPRISE=gpt-4o  
<br/>\# --- AI --- Marketing (Groq) ---  
GROQ_API_KEY=gsk*\[YOUR*GROQ_KEY\]  
GROQ_MODEL_LLM=llama-3.3-70b-versatile  
GROQ_MODEL_FAST=llama-3.1-8b-instant  
<br/>\# --- Email (Resend) ---  
RESEND_API_KEY=re*\[YOUR*RESEND_KEY\]  
RESEND_FROM_EMAIL=<noreply@forwardos.com>  
<br/>\# --- Domain & SSL ---  
DOMAIN_NAME=forwardos.com  
CLOUDFLARE_API_TOKEN=\[YOUR_CLOUDFLARE_TOKEN\]  
<br/>\# --- Monitoring ---  
GRAFANA_ADMIN_PASSWORD=\[GENERATE_STRONG_PASSWORD\]  
<br/>\# --- Payments (Stripe) ---  
STRIPE_PUBLIC_KEY=pk_test*\[YOUR*KEY\]  
STRIPE_SECRET_KEY=sk_test*\[YOUR*KEY\]  
STRIPE_WEBHOOK_SECRET=whsec*\[YOUR*SECRET\]  
STRIPE_STARTER_PRICE_ID=price*\[ID\]  
STRIPE*GROWTH_PRICE_ID=price*\[ID\]  
STRIPE*ENTERPRISE_PRICE_ID=price*\[ID\]  
<br/>\# --- Security ---  
JWT_SECRET=\[GENERATE_256_BIT_SECRET\]  
JWT_EXPIRATION_MS=1800000  
JWT_REFRESH_EXPIRATION_MS=604800000  
<br/>\# --- Feature Flags ---  
FEATURE_AI_SUGGESTIONS=true  
FEATURE_PWA=false  
FEATURE_ANNUAL_BILLING=true  
FEATURE_REFERRAL_ENGINE=true  
FEATURE_SHARE_LINK=true  
FEATURE_CUSTOMER_PORTAL=false  
FEATURE_COMMUNITY_TEMPLATES=false  
FEATURE_WHITE_LABEL=false

# Appendix C: Glossary

| **Term**      | **Definition**                                                        |
| ------------- | --------------------------------------------------------------------- |
| B/L           | Bill of Lading - legal document between shipper and carrier           |
| ---           | ---                                                                   |
| CAC           | Customer Acquisition Cost - total cost to acquire one customer        |
| ---           | ---                                                                   |
| E&O Insurance | Errors & Omissions - professional liability coverage                  |
| ---           | ---                                                                   |
| FIATA         | International Federation of Freight Forwarders Associations           |
| ---           | ---                                                                   |
| HS Code       | Harmonized System Code - standardized product classification          |
| ---           | ---                                                                   |
| HITL          | Human-in-the-Loop - human review for AI output below threshold        |
| ---           | ---                                                                   |
| Incoterms     | International Commercial Terms - standardized trade terms             |
| ---           | ---                                                                   |
| JSONB         | PostgreSQL binary JSON - flexible schema storage                      |
| ---           | ---                                                                   |
| LTV           | Lifetime Value - total revenue from a customer over time              |
| ---           | ---                                                                   |
| MRR           | Monthly Recurring Revenue - predictable monthly subscription revenue  |
| ---           | ---                                                                   |
| NVOCC         | Non-Vessel Operating Common Carrier - freight forwarder without ships |
| ---           | ---                                                                   |
| OCR           | Optical Character Recognition - image-to-text technology              |
| ---           | ---                                                                   |
| PWA           | Progressive Web App - web app with native app features                |
| ---           | ---                                                                   |
| RLS           | Row-Level Security - PostgreSQL feature for tenant isolation          |
| ---           | ---                                                                   |
| SOC 2         | Service Organization Control 2 - audit framework for data handling    |
| ---           | ---                                                                   |
| SMB           | Small and Medium Business - <500 employees                            |
| ---           | ---                                                                   |
| SSE           | Server-Sent Events - one-way real-time communication from server      |
| ---           | ---                                                                   |
| Tesseract     | Open-source OCR engine by Google                                      |
| ---           | ---                                                                   |
| WCA           | World Cargo Alliance - network of independent freight forwarders      |
| ---           | ---                                                                   |

# Final Verdict

**ForwardOS v3.1-FINAL is the most executable version of this opportunity.**

The structural advantages are intact. The risks are mitigated. The costs are minimized. The founder workload is sustainable. The pricing is honest. The competitive positioning is sharp.

## What v3.1 Achieves

• Reduces infrastructure cost by 83% (\$300 → \$75/month)

• Reduces founder sales time by 70% (15 → 9.5 hrs/week)

• Reduces founder total time by 26% (57 → 42 hrs/week)

• Extends runway from 6 months to 18+ months with honest pricing

• Addresses all 5 critical failure modes with concrete mitigations

• One-Table Orchestrator simplifies development and maintenance

• Tiered pricing (\$79-199-449+) captures SMB market without sticker shock

• Share Link gives Starter users customer-facing value without portal complexity

• Email ingestion in Starter creates daily habit formation

## What v3.1 Does NOT Fix

• Distribution is still hard. AI automation helps but does not eliminate the problem.

• The 90-point threshold is still not cleared. The gap is 2.15 points.

• Execution remains the variable. No amount of planning eliminates the need for disciplined, patient execution.

## The Path Forward

1\. Apply 3 critical fixes (churn model, tiered pricing, compliance shield) - 1 week

2\. Run 5-week validation sprint - Weeks 2-6

3\. If GO (3+ pilots, <8% churn): Execute v3.1 Month 1-6 roadmap with One-Table Orchestrator

4\. If NO-GO (&lt;2 pilots, &gt;12% churn): Document learnings and pivot - with \$500 lost, not \$5,000

**The hard truth remains:**

_"The only remaining variable is execution."_

**But v3.1-FINAL makes execution more survivable.**

\--- End of Document ---

ForwardOS v3.1-FINAL - Complete System Design, Pricing & Execution Plan

One-Table Orchestrator | Tiered Pricing (\$79-199-449+) | Competitive Intelligence | 6-Month Roadmap

Prepared: June 2026 | Classification: Internal - Solo Founder Execution Blueprint

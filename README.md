## Modules & Business Logic Overview

This document describes the business logic and responsibilities of each module in ForwardOS v3.1-FINAL-CORRECTED.

### Module 1: Core One-Table Application Orchestrator (Foundation)
- **Purpose**: Single source of truth for the entire document lifecycle.
- **Main Table**: `document_processing_state` (One-Table design).
- **Key Features**:
  - Manages states: `UPLOADED → OCR → EXTRACTION → TEMPLATE_MATCHING → DOCUMENT_GENERATION → COMPLETED`
  - Uses optimistic locking (`version` column) to prevent race conditions.
  - Direct `tenant_id` for performant Row-Level Security (RLS).
  - Async processing via RabbitMQ workers.
- **Current Status**: Base implemented. Needs full alignment with corrected schema + optimistic locking.
- **Critical Endpoints**: `/api/orchestrator/start`, `/update-step`, `/complete`, `/fail`, `/retry`.

### Module 2: AI Document Understanding (Tiered)
- **Purpose**: Classify documents and extract structured data using AI.
- **Business Logic**:
  - Classifies document type (Bill of Lading, Invoice, Packing List, etc.) using GPT-4o mini.
  - Extracts fields using schema-guided prompts + confidence scoring.
  - Tiered approach:
    - **Starter**: Tesseract OCR + GPT-4o mini
    - **Growth+**: Google Document AI (primary) + fallback
  - Stores results in `extracted_data` (JSONB) with per-field confidence.
- **Current Status**: Implemented (simulated AI/OCR present in repo; real provider integration pending).
- **Key Output**: Updates `document_processing_state.extracted_data` and `confidence_score`.

### Module 3: Template Orchestration
- **Purpose**: Match documents to the correct trade-lane + carrier template.
- **Business Logic**:
  - Stores 64+ global templates (lane × carrier × document type).
  - Matches extracted data against template rules.
  - Supports custom templates per tenant (Growth+).
  - Falls back to generic template if no match is found.
- **Current Status**: Partially implemented (templates table + JRXML seeding).

### Module 4: Document Generation
- **Purpose**: Generate final PDF documents using templates.
- **Business Logic**:
  - Uses JasperReports (embedded) to render PDFs.
  - Applies watermarks for Starter tier (configurable).
  - Stores generated file URL in the orchestrator.
  - Supports version history of generated documents.
- **Current Status**: Implemented (JasperReports + watermarking code present; runtime dependencies may require network to download).

### Module 5: Workflow & Approval (Tiered)
- **Purpose**: Human review and approval workflow based on confidence.
- **Business Logic**:
  - Documents with low confidence are routed to review queue.
  - Tiered thresholds:
    - Starter: Auto-complete if confidence ≥ 90%
    - Growth: Multi-step approval (Operator → Reviewer → Approver)
  - AI suggests corrections for validation failures.
  - Approve action triggers PDF generation.
- **Current Status**: Implemented with review endpoints.

### Module 6: Customer Portal & Share Link
- **Purpose**: Allow customers to view documents without login.
- **Business Logic**:
  - Generates time-limited magic links (`/s/{token}`).
  - Public read-only view of shipment + documents.
  - Download access for generated PDFs.
  - Starter uses Share Link only. Growth+ gets branded portal.
- **Current Status**: Implemented.

### Module 7: Analytics Dashboard
- **Purpose**: Provide insights on document processing performance.
- **Business Logic**:
  - Nightly aggregation job calculates processed/failed documents and time saved.
  - Starter: Last 7 days view.
  - Growth+: Unlimited history + CSV export.
  - Shows trends, error rates, and time saved.
- **Current Status**: Implemented with dashboard and aggregation job.

### Module 8: Email Auto-Ingestion (Corrected)
- **Purpose**: Automatically process documents received via email.
- **Business Logic**:
  - Polls IMAP inboxes in **READ_ONLY** mode (never deletes emails).
  - Deduplicates using `Message-ID` header.
  - Enforces tier limits (1 inbox for Starter).
  - Heuristically links emails to existing shipments/documents.
  - Creates new `document_processing_state` records.
- **Current Status**: Implemented (with some security improvements needed for password handling).

### Module 9: Search + Filters
- **Purpose**: Allow users to find documents quickly.
- **Business Logic**:
  - Starter: PostgreSQL LIKE + JSONB text search on `extracted_data`.
  - Growth+: Full-text search (Meilisearch planned later).
  - Filters by status, step, date, and document type.
- **Current Status**: Implemented with basic PostgreSQL search.

### Module 10: Tenant & Billing Management
- **Purpose**: Manage tenants, users, and subscription tiers.
- **Business Logic**:
  - Tenants have tiers (`starter`, `growth`, `enterprise`).
  - `SimpleTierGatekeeper` enforces feature and document limits.
  - Hardcoded tier checks in Month 1, planned migration to database-driven checks.
  - Stripe webhook endpoint exists (signature verification stubbed).
- **Current Status**: Implemented with basic tenant/user management.

---

## Current Implementation Status Summary

| Module | Status          | Priority to Fix/Complete |
|--------|-----------------|--------------------------|
| 1      | Partial         | High                     |
| 2      | Missing         | **Critical**             |
| 3      | Partial         | Medium                   |
| 4      | Missing         | **Critical**             |
| 5      | Implemented     | Low                      |
| 6      | Implemented     | Low                      |
| 7      | Implemented     | Low                      |
| 8      | Implemented     | Medium (security)        |
| 9      | Implemented     | Low                      |
| 10     | Implemented     | Low                      |

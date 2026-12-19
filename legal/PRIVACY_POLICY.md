# Infoveri – Privacy Policy

**Version:** 1.0  
**Effective date:** [DD Month YYYY]  
**Operated by:** [Organization legal name], [registered address]

> **Template notice (delete before publishing):** This policy is a carefully drafted template for an application that handles sensitive legal and investigation records. It is not legal advice. Before real use, have a qualified lawyer review it against the laws that apply to you (for example India's Digital Personal Data Protection Act, 2023 and its rules, the Information Technology Act, 2000 and rules made under it, and any sector, court or police rules), and fill in every `[bracketed]` item. Where this policy says "[confirm]", check the fact against your real setup.

## 1. What this policy covers

This policy explains what personal data **Infoveri** (the "Service") handles, why, how it is protected, who it is shared with, how long it is kept, and what choices and rights you have. It covers two groups of people:

- **Users:** officers, prosecutors, clerks, analysts, auditors and administrators who have an account.
- **People named in records:** victims, witnesses, suspects, accused persons, complainants, minors and others whose information appears in documents that users upload.

## 2. Who is responsible for the data

- For **account and security data**, [Organization legal name] ("we") decides why and how it is handled.
- For **case records and documents**, the **Organization that deploys and uses Infoveri** (for example a police unit, court or legal department; [Organization / agency name]) decides what is stored and why, and is responsible for having a lawful basis and authority to hold it. We handle that content only to provide the Service. Requests about case records should go to that Organization first.

## 3. What data we handle

**a) Account data:** full name, email, badge or employee ID, role, department, account status, a salted hash of your password (never the password itself), two-step verification setting, your public signing key and its fingerprint, and last sign-in time.

**b) Records and documents (Content):** files and details that users upload, such as FIRs, statements, charge sheets, court filings, evidence records and forensic reports, with their titles, tags, classification, version history, comments, approvals and legal holds. They may contain **sensitive personal data**, including identity details, addresses, health or biometric information, allegations, and information about minors. For files, we keep a cryptographic fingerprint (SHA-256) of the original.

**c) Activity and security data (audit trail):** who did what and when: sign-ins and failed attempts, views, searches, downloads, uploads, shares, approvals, denied attempts, the network address (IP address) and, where available, device or browser information.

**d) Technical data:** server logs, error reports, and performance metrics. These must not contain file contents, passwords, tokens or keys.

**e) Communications:** emails we send you (invitations, password resets, notifications) and your replies to us.

**We do not** use advertising or tracking cookies, we do not sell personal data, and we do not use Content to train advertising or marketing systems. [confirm: no analytics tools are used]

## 4. Cookies and similar storage

The Service keeps your sign-in session token in your browser's **session storage** (cleared when you close the browser tab or window) and in memory. It does not use advertising cookies. If we add any other cookie or storage, we will say so here. [confirm]

## 5. Why we use data, and our legal basis

| Purpose | Data | Basis |
|---|---|---|
| Create and manage accounts, authenticate you, control access by role and case | Account data | Performing the Service for you and your Organization; your agreement to the Terms |
| Store, protect, version, search, share and approve records | Content | Your Organization's lawful authority and legal duties (including legal, investigative, prosecutorial or judicial functions); [consent where the law requires it] |
| Keep a tamper-evident audit trail, detect misuse, investigate incidents | Activity and security data | Legitimate security interests, legal obligations, and your Organization's lawful oversight |
| Send required service emails | Account data | Performing the Service |
| Meet legal duties, respond to lawful orders and requests | Any data needed | Legal obligation |
| Keep the Service secure, stable and improved | Technical data | Legitimate interests |

Where the law relies on consent, you may withdraw it, but this does not affect earlier lawful processing and may stop you from using the Service. Where data is held under a legal duty or for a legal claim, we cannot delete it on request.

## 6. How we protect data

- **Encryption in transit:** connections use HTTPS (TLS).
- **Encryption of files:** every file is **encrypted by our servers (AES-256-GCM, with a unique key per file version)** *before* it reaches storage. The storage provider holds only unreadable data. Encryption keys are kept separately from the data and are not stored in the database. The storage provider also encrypts its disks.
- **Passwords:** stored only as strong salted hashes. Private signing keys stay with the user and are never uploaded.
- **Access control:** role-based access, per-case permissions and classification levels, with temporary and revocable sharing.
- **Integrity:** SHA-256 fingerprints, immutable versions, digital signatures and a hash-chained audit trail that shows if entries were altered.
- **Operations:** limited administrator access, rate limiting, account lockout, security logging, dependency and image scanning, and monitored infrastructure.
- **Searching:** Secret records are not indexed by content. Titles and tags of other records are searchable by authorized users.

No system is perfectly secure. If a breach affects personal data, we will act to contain it, investigate, and notify the affected Organization, the authorities and affected people as the law requires. [Breach contact: [security contact email]]

## 7. Who we share data with

We share data only as needed:

- **Within the Service:** with other users **only** as role, case permissions, classification and sharing rules allow, and with auditors and administrators for oversight.
- **Service providers (processors)** who help us run the Service, under written duties to protect the data:
  - **Supabase** for the database and file storage ([region: ap-south-1, Mumbai] [confirm]);
  - **Amazon Web Services** for hosting the application ([region: us-east-1, N. Virginia] [confirm]);
  - **[Email provider]** for service emails;
  - **[Monitoring / alerting tools]**, which must not receive case content. [confirm]
- **Authorities and courts,** where the law requires or permits it, or where a valid order is served on us.
- **Successors,** if the Service is transferred to another operator, who must continue to protect the data.

We do not sell or rent personal data.

## 8. International transfers

Some providers store or process data outside the country where you or the data subjects are. Where the application runs in a different region from the database or storage, data travels between them over encrypted connections. We choose providers that give appropriate safeguards and we follow the transfer rules of the applicable law, including any restrictions on transferring certain categories of data. [confirm regions and any legal restrictions for your data]

## 9. How long we keep data

- **Records and documents:** for the period set by your Organization's **retention policy** and the law. A document under a **legal hold** is kept until the hold is released. After the retention period and any hold, we delete or anonymize it as set by your Organization. [period: [x] years]
- **Account data:** while your account is active and then for [x] years, so the audit trail stays meaningful.
- **Audit trail:** [x] years. Because it is **append-only and tamper-evident**, individual entries cannot be edited or deleted through the Service. This is a deliberate safeguard, and the entries contain only the minimum personal details needed (user, action, time, IP address).
- **Technical logs:** [30–90 days].
- **Backups:** kept for [x days] and deleted on a cycle.

## 9A. Minors

The Service is for adult, authorized staff and is not offered to children. Records can contain information about minors; these must be handled under the strictest classification and the child-protection rules that apply to your Organization.

## 10. Your rights

Depending on the law that applies, and subject to legal limits, you can ask to:

- **access** a summary of your personal data we hold and how it is used;
- **correct** or complete inaccurate data;
- **erase** data that is no longer needed (not where we must keep it, for example under a legal hold, a retention rule, a legal claim, or for the audit trail);
- **withdraw consent**, where processing is based on consent;
- **get your grievance resolved** and, where the law provides, **nominate** another person to exercise your rights if you die or cannot act;
- **complain** to the data protection authority or other competent body.

**People named in records:** requests about case records (for example to see or correct a statement) are decided by the Organization that holds the case and are limited by investigation, court and confidentiality rules. We will pass such requests on to it.

**How to ask:** write to the Grievance Officer below. We may need to confirm who you are. We aim to respond within [30] days, or sooner if the law sets a shorter time.

## 11. Grievance Officer and contact

**Grievance Officer:** [Name], [designation]  
**Email:** [email]   **Phone:** [number]   **Address:** [postal address]  
**Data protection / privacy contact:** [email]  
**Security issues:** [security contact email]

## 12. Changes to this policy

We may update this policy. Each version has a number and date. When it changes in a way that matters, you will be asked to accept the new version again before you continue. Earlier versions are available on request.

## 13. Demonstration use *(keep only if this is an academic or demo deployment)*

If the Service is run as a student, academic or demonstration project, use only **sample or anonymized data**. Do not upload real case records or real people's personal data. In that mode, this policy describes the design of the system, not a production data processing arrangement.

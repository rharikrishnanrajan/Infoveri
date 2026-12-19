package com.legaldms.dmsbackend.repository;

/**
 * SQL mirror of {@link com.legaldms.dmsbackend.security.AccessPolicy#canAccessDocument}
 * for non-global readers. ADMIN and AUDITOR bypass this predicate.
 */
final class DocumentAccessSql {

    private DocumentAccessSql() {
    }

    static String accessibleDocumentPredicate(String documentAlias) {
        return """
                (
                    EXISTS (
                        SELECT 1 FROM cases acc_case
                        WHERE acc_case.id = %1$s.case_id
                          AND (
                              acc_case.lead_officer_id = :userId
                              OR EXISTS (
                                  SELECT 1 FROM case_members acc_cm
                                  WHERE acc_cm.case_id = %1$s.case_id
                                    AND acc_cm.user_id = :userId
                              )
                          )
                          AND (
                              CAST(%1$s.classification AS TEXT) <> 'SECRET'
                              OR acc_case.lead_officer_id = :userId
                              OR EXISTS (
                                  SELECT 1 FROM case_members acc_cm_edit
                                  WHERE acc_cm_edit.case_id = %1$s.case_id
                                    AND acc_cm_edit.user_id = :userId
                                    AND CAST(acc_cm_edit.access AS TEXT) = 'EDIT'
                              )
                          )
                    )
                    OR EXISTS (
                        SELECT 1 FROM document_shares acc_share
                        WHERE acc_share.document_id = %1$s.id
                          AND acc_share.shared_with = :userId
                          AND acc_share.revoked_at IS NULL
                          AND (acc_share.expires_at IS NULL OR acc_share.expires_at > :now)
                    )
                )
                """.formatted(documentAlias);
    }
}

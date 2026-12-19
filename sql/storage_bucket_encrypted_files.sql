-- Infoveri: allow the encrypted files the backend writes to the "documents" bucket.
-- The backend encrypts every file before upload and sends it as application/octet-stream,
-- so the bucket must accept that type. The backend (not the bucket) checks the real file type.
-- Run once in the Supabase SQL Editor of the Infoveri project.

update storage.buckets
set allowed_mime_types = array['application/octet-stream']
where id = 'documents';

-- Check (should show public = false, limit 52428800, and application/octet-stream):
select id, public, file_size_limit, allowed_mime_types
from storage.buckets
where id = 'documents';

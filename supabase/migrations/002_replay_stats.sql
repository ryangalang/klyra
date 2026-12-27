-- Non-destructive migration: allow unified cross-device monthly Replay stats records.
alter table public.library_records
    drop constraint if exists library_records_kind_check;

alter table public.library_records
    add constraint library_records_kind_check
    check (kind in ('track', 'playlist', 'like', 'follow', 'event', 'preferences', 'stats_month'));

-- Under which ID the storage service keeps each file. Only the module storage uses this table.
CREATE TABLE stored_files (
    file_key   TEXT PRIMARY KEY,
    -- The name of the service, such as IMAGEKIT. Later, files can be in two services while we move them.
    service    TEXT NOT NULL,
    service_id TEXT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

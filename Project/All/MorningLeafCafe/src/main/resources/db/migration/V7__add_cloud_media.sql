ALTER TABLE dish_media ADD cloud_public_id NVARCHAR(255) NULL;
ALTER TABLE dish_media ADD cloud_name NVARCHAR(100) NULL;

-- Durable cleanup requests survive process restarts and SQL rollbacks.
CREATE TABLE cloud_media_cleanup (
    public_id NVARCHAR(255) NOT NULL,
    cloud_name NVARCHAR(100) NOT NULL,
    resource_type VARCHAR(10) NOT NULL,
    not_before DATETIME2(6) NOT NULL,
    created_at DATETIME2(6) NOT NULL DEFAULT SYSDATETIME(),
    CONSTRAINT ck_cloud_media_cleanup_type CHECK (resource_type IN ('image', 'video')),
    CONSTRAINT pk_cloud_media_cleanup PRIMARY KEY (cloud_name, public_id)
);

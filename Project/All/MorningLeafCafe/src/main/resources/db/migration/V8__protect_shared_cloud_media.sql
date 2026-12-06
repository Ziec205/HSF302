-- Seed assets may be referenced by other databases, so deleting one row must not delete the shared asset.
ALTER TABLE dish_media ADD cloud_shared BIT NOT NULL CONSTRAINT df_dish_media_cloud_shared DEFAULT 0;

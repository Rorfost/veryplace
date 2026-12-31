-- True when everybody who has the link and a login can edit. Only for notes and collections, and never without a yes of
-- the owner.
ALTER TABLE shared_items
    ADD COLUMN visitors_can_edit BOOLEAN NOT NULL DEFAULT FALSE,
    ADD CONSTRAINT shared_items_visitors_can_edit CHECK (NOT visitors_can_edit OR kind IN ('NOTE', 'COLLECTION'));

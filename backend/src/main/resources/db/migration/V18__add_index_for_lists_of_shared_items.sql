-- For the list of everything of one kind that a user shares. The ID is in the order of time.
CREATE INDEX shared_items_list_idx ON shared_items (account_id, kind, id);

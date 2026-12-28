-- The last day in UTC on which the user opened VeryPlace, to count how many new users come back. Only this one day, and
-- never a list of days.
ALTER TABLE accounts ADD COLUMN last_active_on DATE;

-- How many of the new users of this day saved or shared something in their first 24 hours, and how many of them came back
-- on one of the next 7 days. Empty until this time is over.
ALTER TABLE daily_numbers
    ADD COLUMN started_users BIGINT,
    ADD COLUMN returned_users BIGINT;

-- Sample students and listings, matching the offline demo in app/DemoData.java.
-- Every sample account's password is Password1! (log in as demo@mail.utoronto.ca).

with hash as (select extensions.crypt('Password1!', extensions.gen_salt('bf', 10)) as h),
new_users as (
  insert into public.users (username, email, first_name, last_name, campus, bio, password_hash)
  select u.username, u.username || '@mail.utoronto.ca', u.first_name, u.last_name, u.campus, u.bio, hash.h
  from hash, (values
    ('demo', 'Demo', 'Student', 'St. George', 'Second-year CS student. Usually around Bahen or Robarts.'),
    ('mayachen', 'Maya', 'Chen', 'St. George', 'Moving out in April, so everything must go!'),
    ('arjunp', 'Arjun', 'Patel', 'Mississauga', 'Engineering at UTM. Happy to meet at the Instructional Centre.'),
    ('sofiar', 'Sofia', 'Rossi', 'Scarborough', 'Life sci student, selling things I don''t use anymore.')
  ) as u (username, first_name, last_name, campus, bio)
  returning username, campus
)
insert into public.listings (seller, title, description, price, categories, condition, campus, posted_at)
select l.seller, l.title, l.description, l.price, array[l.category], l.condition, nu.campus, now() - l.age
from (values
  ('mayachen', 'CSC207 textbook (Design Patterns)', 'Clean copy with a few highlighted pages. Great for the design patterns unit.', 35, 'Books', 'Good', interval '2 hours'),
  ('arjunp', 'Road bike, 54cm frame', 'Shimano gears, new brake pads this fall. Lock included. Pick up at UTM.', 180, 'Bikes & gear', 'Good', interval '5 hours'),
  ('sofiar', 'IKEA desk lamp', 'Warm white LED bulb included. Works perfectly.', 12, 'Home & kitchen', 'Like new', interval '9 hours'),
  ('mayachen', 'Two-seat sofa', 'Grey fabric, very comfy. You''ll need a friend to help carry it.', 120, 'Furniture', 'Fair', interval '1 day'),
  ('arjunp', 'TI-84 Plus graphing calculator', 'Allowed in most math and stats exams. Batteries included.', 60, 'Electronics', 'Like new', interval '27 hours'),
  ('sofiar', 'BIO130 lab coat and goggles', 'Used for one term. Size M.', 15, 'Clothing', 'Good', interval '2 days'),
  ('mayachen', 'Mini fridge', 'Perfect for residence. Quiet and cold.', 75, 'Home & kitchen', 'Good', interval '3 days'),
  ('demo', 'MAT137 course notes bundle', 'Printed and annotated lecture notes for the whole year.', 20, 'Books', 'Good', interval '4 days'),
  ('arjunp', 'Noise-cancelling headphones', 'Over-ear, about two hours of battery left on a full charge. Case included.', 95, 'Electronics', 'Fair', interval '5 days'),
  ('sofiar', 'UofT varsity hoodie', 'Navy, size L, worn a handful of times.', 30, 'Clothing', 'Like new', interval '6 days'),
  ('mayachen', 'Bookshelf, 5 shelves', 'Solid wood. Some scuffs on the side.', 40, 'Furniture', 'Good', interval '8 days'),
  ('demo', 'Free moving boxes', 'About ten boxes, various sizes. Come grab them.', 0, 'Other', 'Good', interval '9 days')
) as l (seller, title, description, price, category, condition, age)
join new_users nu on nu.username = l.seller;

insert into public.reviews (reviewer, seller, stars, comment) values
  ('demo', 'mayachen', 5, 'Quick and friendly.'),
  ('sofiar', 'mayachen', 4.5, 'Item as described.'),
  ('mayachen', 'arjunp', 4, 'Easy pickup.');

insert into public.bookmarks (username, listing_id, created_at)
select 'demo', id, now() - interval '1 minute' * row_number() over (order by title desc)
from public.listings where title in ('TI-84 Plus graphing calculator', 'Road bike, 54cm frame');

-- A sample chat between the demo account and Maya about the textbook.
with conv as (
  insert into public.conversations (listing_id, buyer, seller, created_at, last_message_at)
  select id, 'demo', 'mayachen', now() - interval '50 minutes', now() - interval '20 minutes'
  from public.listings where title = 'CSC207 textbook (Design Patterns)'
  returning id
)
insert into public.messages (conversation_id, sender, body, sent_at)
select conv.id, m.sender, m.body, now() - m.age
from conv, (values
  ('demo', 'Hi! Is the CSC207 textbook still available?', interval '50 minutes'),
  ('mayachen', 'Yes it is! The highlighting is only in the first few chapters.', interval '42 minutes'),
  ('demo', 'Great. Could we meet at Bahen tomorrow around 2?', interval '30 minutes'),
  ('mayachen', 'Works for me, see you in the lobby.', interval '20 minutes')
) as m (sender, body, age);

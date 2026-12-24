-- Separate on-page H1 for blogs. Until now the meta title (blog_title) was also
-- rendered as the H1. NULL means "use blog_title", so existing blogs are unchanged.
ALTER TABLE blogs
  ADD COLUMN blog_h1 VARCHAR(255) NULL AFTER blog_title;

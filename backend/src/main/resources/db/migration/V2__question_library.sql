ALTER TABLE questions ADD COLUMN IF NOT EXISTS category VARCHAR(20);

INSERT INTO questions(id,code,prompt,type,sort_order,category) VALUES
(gen_random_uuid(),'real-best','What is the best thing about me?','TEXT',101,'REAL'),
(gen_random_uuid(),'real-improve','What is one thing I should improve?','TEXT',102,'REAL'),
(gen_random_uuid(),'real-secret','Can I be trusted with a secret?','TEXT',103,'REAL'),
(gen_random_uuid(),'real-listen','Do I listen when someone needs me?','TEXT',104,'REAL'),
(gen_random_uuid(),'real-notice','What do you think I don''t notice about myself?','TEXT',105,'REAL'),
(gen_random_uuid(),'real-friend','Am I a good friend? Be honest.','TEXT',106,'REAL'),
(gen_random_uuid(),'real-habit','What is one habit I should change?','TEXT',107,'REAL'),
(gen_random_uuid(),'real-best-time','When do you think I am at my best?','TEXT',108,'REAL'),
(gen_random_uuid(),'real-understand','What is something you wish I understood?','TEXT',109,'REAL'),
(gen_random_uuid(),'real-respect','What is one thing you respect about me?','TEXT',110,'REAL'),
(gen_random_uuid(),'deep-first','What was your first impression of me?','TEXT',201,'PERSONAL'),
(gen_random_uuid(),'deep-change','Has your opinion of me changed? How?','TEXT',202,'PERSONAL'),
(gen_random_uuid(),'deep-appreciated','When have I made you feel appreciated?','TEXT',203,'PERSONAL'),
(gen_random_uuid(),'deep-memory','What is one memory with me you will never forget?','TEXT',204,'PERSONAL'),
(gen_random_uuid(),'deep-good-at','What do you think I am secretly good at?','TEXT',205,'PERSONAL'),
(gen_random_uuid(),'deep-become','What kind of person do you think I will become?','TEXT',206,'PERSONAL'),
(gen_random_uuid(),'deep-never-change','What should I never change about myself?','TEXT',207,'PERSONAL'),
(gen_random_uuid(),'deep-tell','Is there something you always wanted to tell me?','TEXT',208,'PERSONAL'),
(gen_random_uuid(),'deep-different','What do you think makes me different?','TEXT',209,'PERSONAL'),
(gen_random_uuid(),'deep-lesson','If you could give me one life lesson, what would it be?','TEXT',210,'PERSONAL'),
(gen_random_uuid(),'funny-drama','What is my biggest drama moment?','TEXT',301,'FUNNY'),
(gen_random_uuid(),'funny-excuse','What excuse do I use all the time?','TEXT',302,'FUNNY'),
(gen_random_uuid(),'funny-famous','If I became famous, what would it be for?','TEXT',303,'FUNNY'),
(gen_random_uuid(),'funny-predictable','What is my most predictable behaviour?','TEXT',304,'FUNNY'),
(gen_random_uuid(),'funny-meme','If I were a meme, which one would I be?','TEXT',305,'FUNNY'),
(gen_random_uuid(),'funny-habit','What is my most annoying habit?','TEXT',306,'FUNNY'),
(gen_random_uuid(),'funny-phone','Would I survive one day without my phone?','TEXT',307,'FUNNY'),
(gen_random_uuid(),'funny-rich','What would I do if I suddenly became rich?','TEXT',308,'FUNNY'),
(gen_random_uuid(),'funny-serious','What is something I take way too seriously?','TEXT',309,'FUNNY'),
(gen_random_uuid(),'funny-movie','If I were a movie character, who would I be?','TEXT',310,'FUNNY'),
(gen_random_uuid(),'optional-anything','Anything else you want to tell me?','TEXT',400,'OPTIONAL')
ON CONFLICT (code) DO UPDATE SET prompt=EXCLUDED.prompt, category=EXCLUDED.category;

CREATE TABLE mirror_questions (
  mirror_id UUID NOT NULL REFERENCES mirrors(id) ON DELETE CASCADE,
  question_id UUID NOT NULL REFERENCES questions(id) ON DELETE CASCADE,
  sort_order INT NOT NULL,
  PRIMARY KEY (mirror_id,question_id)
);
CREATE INDEX idx_mirror_questions_mirror ON mirror_questions(mirror_id);

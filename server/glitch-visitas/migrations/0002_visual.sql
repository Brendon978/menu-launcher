-- Visual do Estúdio do Glitch (corpo, olhos, antena, cores, tamanho). Vazio = o clássico.
ALTER TABLE glitches ADD COLUMN look TEXT NOT NULL DEFAULT '';

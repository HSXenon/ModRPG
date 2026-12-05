execute unless entity @a run return 0
scoreboard objectives add shots_t dummy
scoreboard players add #t shots_t 1
execute if score #t shots_t matches 1 run function shots:setup

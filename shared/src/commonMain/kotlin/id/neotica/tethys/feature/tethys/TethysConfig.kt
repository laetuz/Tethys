package id.neotica.tethys.feature.tethys

object TethysConfig {
    const val RESPAWN_DELAY_FRAMES = 180
    const val BITE_DURATION_FRAMES = 40

    const val MAX_FOOD = 5
    const val FOOD_LIFETIME_FRAMES = 480f

    const val SHARK_CHASE_ACCEL = 0.06f
    const val SHARK_MAX_SPEED = 2.6f
    const val SHARK_EAT_RADIUS = 26f
    const val SHARK_BOB_FREQUENCY = 0.035f
    const val SHARK_BOB_AMPLITUDE = 0.18f

    const val NEED_MAX = 100f
    const val NEED_FLOOR = 10f
    const val HUNGER_DECAY_PER_MIN = 1.0f
    const val JOY_DECAY_PER_MIN = 0.5f
    const val ENERGY_DECAY_PER_MIN = 0.4f
    const val REST_ENERGY_GAIN_PER_MIN = 1.5f
    const val NEEDS_SAVE_INTERVAL_MS = 30_000L
    const val OFFLINE_DECAY_CAP_MS = 12L * 60 * 60 * 1000

    const val SLEEPY_ENTER = 25f
    const val SLEEPY_EXIT = 40f
    const val HUNGRY_ENTER = 30f
    const val HUNGRY_EXIT = 45f
    const val BORED_ENTER = 35f
    const val BORED_EXIT = 50f
    const val STARVING_HUNGER = 15f

    const val PET_JOY_GAIN = 6f
    const val PET_ENERGY_GAIN = 2f
    const val PET_COOLDOWN_FRAMES = 30
    const val FISH_HUNGER_GAIN = 12f
    const val FISH_JOY_GAIN = 5f

    const val THOUGHT_DURATION_FRAMES = 150
    const val THOUGHT_COOLDOWN_FRAMES = 420

    const val CRACK_DURATION_FRAMES = 35
    const val EGG_HITBOX_PADDING = 24f
    const val EGG_FLOOR_GAP = 6f

    const val DRAG_FATIGUE_MS = 2_500L
    const val DRAG_FATIGUE_DISTANCE_FACTOR = 2.0f
    const val ANGER_DURATION_FRAMES = 360
    const val DRAG_ANGER_JOY_PENALTY = 8f
    const val DRAG_ANGER_ENERGY_PENALTY = 12f

    const val FLEE_RADIUS = 140f
    const val PANIC_FRAMES = 60
    const val PANIC_SPEED_MULT = 1.8f
    const val PUFF_DURATION_FRAMES = 90

    const val FISH_SEEK_ACCEL = 0.035f
    const val EATING_FRAMES = 25

    const val WANDER_INTERVAL_MIN = 90
    const val WANDER_INTERVAL_MAX = 240
    const val WANDER_ACCEL = 0.022f
    const val FISH_ROAM_MARGIN = 70f
    const val FISH_ROAM_ARRIVE_RADIUS = 60f
    const val FISH_VELOCITY_DAMPING = 0.985f
    const val FISH_EDGE_MARGIN = 70f
    const val FISH_EDGE_ACCEL = 0.045f
    const val FOOD_SEEKERS_PER_FOOD = 2

    const val SCHOOL_RADIUS = 90f
    const val SCHOOL_SEPARATION = 0.10f
    const val SCHOOL_SEPARATION_PADDING = 10f
    const val SCHOOL_COHESION = 0.0018f
    const val SCHOOL_ALIGNMENT = 0.012f
    const val SCHOOL_MAX_COHESION = 0.03f

    const val ANGLER_HUNT_RADIUS = 260f
    const val ANGLER_HUNT_ACCEL = 0.03f
    const val ANGLER_DIGEST_FRAMES = 900

    const val BUBBLE_SPAWN_INTERVAL = 24
    const val MAX_BUBBLES = 24
    const val BUBBLE_SPEED_MIN = 0.4f
    const val BUBBLE_SPEED_MAX = 1.1f

    const val MAX_PLANTS = 10
    const val PLANT_INITIAL = 6

    const val GLASS_RIPPLE_LIFETIME_FRAMES = 60f
    const val MAX_GLASS_RIPPLES = 3
    const val GLASS_STARTLE_RADIUS_FACTOR = 0.6f
    const val GLASS_STARTLE_MIN_RADIUS = 160f
    const val GLASS_CURIOSITY_FRAMES = 45
    const val GLASS_CURIOSITY_DISTANCE_FACTOR = 0.75f

    const val THEME_COUNT = 6
}

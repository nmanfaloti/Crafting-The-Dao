"""The two words the movements of the fight are told with: see combat_anims.py."""


def move(seconds, ease="smooth", **changes):
    return seconds, ease, changes


def rest(seconds):
    """Back to where the first movement of the weapon starts from."""
    return seconds, "smooth", None

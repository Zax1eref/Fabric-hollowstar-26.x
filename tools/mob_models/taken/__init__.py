"""Looks of every mob that keeps its own entity. TAKEN[mob] is a list of four functions, one per stage, that build a Body."""
TAKEN = {}


def taken(mob, stage):
    def reg(fn):
        TAKEN.setdefault(mob, [None] * 4)[stage - 1] = fn
        return fn
    return reg


import importlib  # noqa: E402
import os  # noqa: E402

for _f in sorted(os.listdir(os.path.dirname(__file__))):
    if _f.endswith('.py') and _f != '__init__.py':
        importlib.import_module('taken.' + _f[:-3])

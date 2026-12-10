import json
import sys

import lizard

result = lizard.analyze_file(sys.argv[1])
print(json.dumps([
    {
        "name": f.name,
        "long_name": f.long_name,
        "start": f.start_line,
        "end": f.end_line,
        "ccn": f.cyclomatic_complexity,
        "nloc": f.nloc,
        "params": len(f.parameters),
    }
    for f in result.function_list
]))

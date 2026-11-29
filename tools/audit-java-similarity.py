"""Read-only token clone screening. Scores describe matching fragments, not authorship."""
import collections
import difflib
import json
import re
import sys
from pathlib import Path

KEYWORDS = set('abstract assert boolean break byte case catch char class const continue default do double else enum extends final finally float for if implements import instanceof int interface long native new package private protected public record return short static strictfp super switch synchronized this throw throws transient try void volatile while true false null var yield'.split())
TOKEN = re.compile(r'"(?:\\.|[^"\\])*"|\'(?:\\.|[^\'\\])*\'|[A-Za-z_$][\w$]*|\d+(?:\.\d+)?|==|!=|->|::|&&|\|\||[^\s]')


def tokens(path, normalized):
    text = path.read_text(encoding='utf-8-sig', errors='replace')
    # Preserve quoted strings (including URLs) while discarding comments.
    text = re.sub(r'"(?:\\.|[^"\\])*"|\'(?:\\.|[^\'\\])*\'|/\*.*?\*/|//[^\n]*',
                  lambda m: '' if m.group().startswith(('//', '/*')) else m.group(), text, flags=re.S)
    text = re.sub(r'^\s*(?:package|import)\s+[^;]+;', '', text, flags=re.M)
    result = TOKEN.findall(text)
    if normalized:
        result = ['ID' if re.fullmatch(r'[A-Za-z_$][\w$]*', t) and t not in KEYWORDS
                  else 'STR' if t.startswith(('"', "'")) else 'NUM' if t[0].isdigit() else t for t in result]
    return result


def compare(local, upstream, normalized):
    width = 40 if normalized else 25
    sources = [(p, tokens(p, normalized)) for p in upstream.rglob('*.java')]
    index = collections.defaultdict(set)
    for i, (_, seq) in enumerate(sources):
        for pos in range(0, len(seq)-width+1, 5):
            index[tuple(seq[pos:pos+width])].add(i)
    matches = []
    for path in local.rglob('*.java'):
        seq = tokens(path, normalized)
        candidates = collections.Counter()
        for pos in range(len(seq)-width+1):
            for i in index.get(tuple(seq[pos:pos+width]), ()):
                candidates[i] += 1
        for i, hits in candidates.most_common(3):
            other, target = sources[i]
            blocks = difflib.SequenceMatcher(None, seq, target, autojunk=False).get_matching_blocks()
            longest = max(blocks, key=lambda b: b.size)
            significant = sum(b.size for b in blocks if b.size >= width)
            matches.append(dict(local=str(path.relative_to(local)), upstream=str(other.relative_to(upstream)),
                                longest_tokens=longest.size, matched_tokens=significant,
                                local_tokens=len(seq), upstream_tokens=len(target),
                                fragment=' '.join(seq[longest.a:longest.a+min(longest.size,160)])))
    return sorted(matches, key=lambda m:m['longest_tokens'], reverse=True)[:40]


if __name__ == '__main__':
    local = Path(sys.argv[1])
    result = {}
    for value in sys.argv[3:]:
        label, root = value.split('=', 1)
        upstream = Path(root)
        result[label] = dict(java_files=len(list(upstream.rglob('*.java'))),
                             exact=compare(local, upstream, False), normalized=compare(local, upstream, True))
    Path(sys.argv[2]).write_text(json.dumps(result, indent=2), encoding='utf-8')
    for label, data in result.items():
        print(label, data['java_files'], 'files')
        for kind in ['exact', 'normalized']:
            print(kind)
            for row in data[kind][:10]:
                print(row['longest_tokens'], row['local'], '<=>', row['upstream'])

#!/usr/bin/env python3
# SPDX-License-Identifier: Apache-2.0
"""Verify that a POSIX native worker cannot retain application file descriptors."""
import os
from pathlib import Path
import subprocess
import sys
import tempfile


def main():
    if os.name == 'nt':
        print('POSIX descriptor check: Windows uses an explicit handle inheritance list')
        return
    import fcntl
    root = Path(__file__).resolve().parents[1]
    jar = root / 'target/bhash-compiler-0.1.0-SNAPSHOT.jar'
    interpreter = os.environ['BHASH_TEST_PYTHON']
    with tempfile.TemporaryDirectory(prefix='bhash-python-descriptors-') as temporary, tempfile.TemporaryFile() as file:
        directory = Path(temporary)
        descriptor = fcntl.fcntl(file.fileno(), fcntl.F_DUPFD, 200)
        try:
            source = directory / 'descriptors.bhash'
            source.write_text('आयात मानक.पाइथन; फलन मुख्य()->शून्य { प्रयास { '
                f'लिखो(पाइथन.आह्वान("os","get_inheritable","[{descriptor}]"));'
                ' } पकड़ो (दोष:अपवाद) { लिखो("closed"); } '
                'लिखो(पाइथन.आह्वान("math","sqrt","[9]")); }', encoding='utf-8')
            executable = directory / 'descriptors'
            subprocess.run(['java', '-jar', str(jar), 'compile', str(source), '--target', 'native', '-o', str(executable)],
                           check=True, timeout=180)
            result = subprocess.run([str(executable)], pass_fds=(descriptor,),
                env={**os.environ, 'BHASH_PYTHON': interpreter, 'BHASH_GC_STRESS': '1'},
                check=True, capture_output=True, encoding='utf-8', timeout=60)
            assert result.stdout == 'closed\n3.0\n', result.stdout
        finally:
            os.close(descriptor)
    print('PASS: the CPython worker does not inherit an application descriptor')


if __name__ == '__main__':
    main()

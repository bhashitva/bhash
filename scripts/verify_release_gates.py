#!/usr/bin/env python3
# SPDX-License-Identifier: Apache-2.0
"""Fail closed unless the selected release run completed the current release gates."""
import argparse
import json
from pathlib import Path
import subprocess

GATE_JOB = 'Required compiler release gates v1'


def require_success(results):
    required = {'managed', 'native-linux', 'native-windows', 'native-macos',
                'python', 'decimal', 'documentation'}
    if set(results) != required or any(value['result'] != 'success' for value in results.values()):
        raise ValueError('Every compiler parity and documentation gate must succeed: ' + str(results))


def verify_run(run, jobs, repository, source_sha):
    if (run.get('status') != 'completed' or run.get('conclusion') != 'success'
            or run.get('event') not in ('push', 'workflow_dispatch')
            or run.get('path') != '.github/workflows/release-python.yml'
            or run.get('head_repository', {}).get('full_name') != repository
            or run.get('head_sha') != source_sha):
        raise ValueError('Release build provenance does not match the requested source')
    # A green historical run is insufficient. Require the fail-closed aggregate
    # and final payload staging job from the SAME successful run attempt.
    for suffix in (GATE_JOB, 'stage'):
        matches = [job for job in jobs if job['name'].split(' / ')[-1] == suffix]
        if (len(matches) != 1 or matches[0].get('status') != 'completed'
                or matches[0].get('conclusion') != 'success'
                or matches[0].get('run_id') != run['id']
                or matches[0].get('run_attempt') != run['run_attempt']):
            raise ValueError('Missing or unsuccessful required release job: ' + suffix)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--results', type=Path)
    parser.add_argument('--repository')
    parser.add_argument('--run', type=int)
    parser.add_argument('--source-sha')
    args = parser.parse_args()
    if args.results:
        require_success(json.loads(args.results.read_text(encoding='utf-8')))
    else:
        if not (args.repository and args.run and args.source_sha):
            parser.error('--repository, --run and --source-sha are required')
        def api(endpoint):
            return json.loads(subprocess.check_output(['gh', 'api', endpoint], text=True))
        prefix = f'repos/{args.repository}/actions/runs/{args.run}'
        run = api(prefix)
        # Scope pagination to the latest attempt; never accept an earlier green job.
        jobs = []
        page = 1
        while True:
            batch = api(prefix + f'/attempts/{run["run_attempt"]}/jobs?per_page=100&page={page}')['jobs']
            jobs.extend(batch)
            if len(batch) < 100:
                break
            page += 1
        verify_run(run, jobs, args.repository, args.source_sha)
    print('Required compiler release gates verified')


if __name__ == '__main__':
    main()

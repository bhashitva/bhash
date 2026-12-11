# SPDX-License-Identifier: Apache-2.0
import copy
import unittest

from verify_release_gates import GATE_JOB, require_success, verify_run


class ReleaseGatesTest(unittest.TestCase):
    def setUp(self):
        self.run = dict(id=12, run_attempt=2, status='completed', conclusion='success',
                        event='workflow_dispatch', path='.github/workflows/release-python.yml',
                        head_repository={'full_name': 'bhashitva/bhash'}, head_sha='a' * 40)
        self.jobs = [dict(name=name, status='completed', conclusion='success', run_id=12, run_attempt=2)
                     for name in ('gates / ' + GATE_JOB, 'stage')]

    def verify(self, jobs=None):
        verify_run(self.run, self.jobs if jobs is None else jobs, 'bhashitva/bhash', 'a' * 40)

    def test_current_successful_run_is_accepted(self):
        self.verify()

    def test_historical_green_build_without_gates_is_rejected(self):
        with self.assertRaisesRegex(ValueError, 'required release job'):
            self.verify(self.jobs[1:])

    def test_skipped_cancelled_failed_pending_or_prior_attempt_cannot_publish(self):
        for index in (0, 1):
            for field, value in [('conclusion', 'skipped'), ('conclusion', 'cancelled'),
                                 ('conclusion', 'failure'), ('status', 'queued'),
                                 ('run_attempt', 1), ('run_id', 11)]:
                with self.subTest(index=index, field=field, value=value):
                    jobs = copy.deepcopy(self.jobs)
                    jobs[index][field] = value
                    with self.assertRaises(ValueError):
                        self.verify(jobs)

    def test_duplicate_verdict_or_wrong_source_workflow_or_repository_is_rejected(self):
        with self.assertRaises(ValueError):
            self.verify(self.jobs + self.jobs[:1])
        for field, value in [('head_sha', 'b' * 40), ('path', '.github/workflows/build.yml'),
                             ('event', 'pull_request'), ('conclusion', 'failure'),
                             ('head_repository', {'full_name': 'fork/bhash'})]:
            with self.subTest(field=field):
                run = self.run | {field: value}
                with self.assertRaises(ValueError):
                    verify_run(run, self.jobs, 'bhashitva/bhash', 'a' * 40)

    def test_aggregate_rejects_missing_extra_or_unsuccessful_gate(self):
        results = {key: {'result': 'success'} for key in
                   ('managed', 'native-linux', 'native-windows', 'native-macos', 'python', 'decimal', 'documentation')}
        require_success(results)
        for value in ('skipped', 'cancelled', 'failure'):
            with self.assertRaises(ValueError):
                require_success(results | {'documentation': {'result': value}})
        for value in ({key: row for key, row in results.items() if key != 'python'},
                      results | {'unexpected': {'result': 'success'}}):
            with self.assertRaises(ValueError):
                require_success(value)


if __name__ == '__main__':
    unittest.main()

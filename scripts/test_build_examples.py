# SPDX-License-Identifier: Apache-2.0
"""Regression checks for example discovery, output paths and failure classification."""
import contextlib
import io
import json
from pathlib import Path
import subprocess
import tempfile
import unittest
from unittest.mock import patch

from build_examples import artifact_path, discover, main, windows_native_container_command


class ExampleBuildTest(unittest.TestCase):
    def test_windows_container_preserves_paths_and_rejects_unmounted_sources(self):
        with tempfile.TemporaryDirectory() as folder:
            root = Path(folder)
            with patch('build_examples.ROOT', root), patch.dict('os.environ', {
                    'JAVA_HOME': str(root / 'jdk'), 'BHASH_TOOLCHAIN_HOME': str(root / 'sdk')}):
                command = windows_native_container_command(root / 'compiler.jar',
                    root / 'examples/भारत & space.bhash', root / 'target/native/hello.exe', root / 'target/tmp')
                self.assertEqual(['docker', 'run', '--rm', '--network', 'none'], command[:5])
                self.assertEqual(r'C:\repo\examples\भारत & space.bhash', command[command.index('compile') + 1])
                self.assertEqual(r'C:\repo\target\native\hello.exe', command[-1])
                self.assertIn('BHASH_NATIVE_TOOLCHAIN=managed', command)
                self.assertNotIn('cmd.exe', command)
                with self.assertRaises(ValueError):
                    windows_native_container_command(root / 'compiler.jar', root.parent / 'outside.bhash',
                                                     root / 'out.exe', root / 'tmp')

    def test_discovery_groups_projects_and_ignores_dependency_snapshots(self):
        with tempfile.TemporaryDirectory() as folder:
            root = Path(folder)
            def put(name, text=""):
                p = root / name
                p.parent.mkdir(parents=True, exist_ok=True)
                p.write_text(text, encoding="utf-8")
            put("hello.bhash")
            put("native/hello.bhash")
            put("app/bhash.project", "sources=src")
            put("app/src/main.bhash")
            put("app/src/helper.bhash")
            put("lib/bhash.project", "kind=library")
            put("lib/src/lib.bhash")
            put("app/.bhash/snapshot/bhash.project", "kind=library")
            put("app/.bhash/snapshot/src/cached.bhash")
            units = discover(root)
            self.assertEqual(["app", "hello", "lib", "native/hello"], [u.name for u in units])
            self.assertEqual(2, len(units[0].files))
            self.assertTrue(units[2].library)
            self.assertEqual(5, sum(len(u.files) for u in units))

    def test_names_cannot_collide_or_overlap_output_directories(self):
        for names in [("same.bhash", "Same/bhash.project"), ("demo.bhash", "demo/other.bhash")]:
            with tempfile.TemporaryDirectory() as folder:
                root = Path(folder)
                for name in names:
                    p = root / name
                    p.parent.mkdir(parents=True, exist_ok=True)
                    p.touch()
                with self.assertRaises(ValueError):
                    discover(root)

    def test_target_paths_preserve_source_subfolders(self):
        root = Path("target/examples")
        self.assertEqual(root / "jvm/native/hello.jar", artifact_path(root, "jvm", "native/hello"))
        self.assertEqual(root / "dotnet/native/hello", artifact_path(root, "clr", "native/hello"))
        self.assertEqual(root / ("native/native/hello.exe" if __import__("os").name == "nt" else "native/native/hello"), artifact_path(root, "native", "native/hello"))

    def test_native_profile_rejections_fail_the_build_for_every_application(self):
        with tempfile.TemporaryDirectory() as folder:
            root = Path(folder)
            examples = root / "examples"
            (examples / "native").mkdir(parents=True)
            for name in ["outside.bhash", "bad.bhash", "native/required.bhash"]:
                (examples / name).touch()
            compiler = root / "compiler.jar"
            compiler.touch()
            def compile_call(command, **kwargs):
                message = "[BH1001] bad syntax" if command[command.index("compile") + 1].endswith("bad.bhash") else "[BH9001] unsupported"
                return subprocess.CompletedProcess(command, 1, "", message)
            with patch("build_examples.shutil.which", return_value="tool"), patch("build_examples.native_unavailable", return_value=None), \
                 patch("build_examples.subprocess.run", side_effect=compile_call), contextlib.redirect_stdout(io.StringIO()):
                status = main(["--compiler", str(compiler), "--examples", str(examples), "--output-root", str(root / "out"), "--target", "native"])
            report = json.loads((root / "out/build-report.json").read_text(encoding="utf-8"))
            self.assertEqual(1, status)
            self.assertEqual(["failed", "failed", "failed"], [e["status"] for e in report["results"]])
            self.assertEqual(0, report["summary"]["unsupported"])
            self.assertFalse(report["success"])

    def test_unavailable_native_is_optional_unless_required(self):
        with tempfile.TemporaryDirectory() as folder:
            root = Path(folder)
            examples = root / "examples"
            examples.mkdir()
            (examples / "hello.bhash").touch()
            compiler = root / "compiler.jar"
            compiler.touch()
            with patch("build_examples.shutil.which", return_value="tool"), patch("build_examples.native_unavailable", return_value="not Linux"), \
                 patch("build_examples.subprocess.run") as run, contextlib.redirect_stdout(io.StringIO()):
                args = ["--compiler", str(compiler), "--examples", str(examples), "--output-root", str(root / "out"), "--target", "native"]
                self.assertEqual(0, main(args))
                self.assertEqual(1, main(args + ["--require-native"]))
                run.assert_not_called()


if __name__ == "__main__":
    unittest.main()

# SPDX-License-Identifier: Apache-2.0
"""Exercise the optional inline chart with a real Bhash Jupyter kernel."""

import argparse
from base64 import b64decode
from io import BytesIO
import json
import os
from pathlib import Path
import sys
from tempfile import TemporaryDirectory

from jupyter_client import KernelManager
from jupyter_client.kernelspec import KernelSpecManager
from PIL import Image
import psutil

from test_kernel import execute

sys.path.insert(0, str(Path(__file__).resolve().parents[2] / "scripts"))
from test_excel_interop import make_input
from test_pandas_workflow import verify_summary


def literal(path):
    return json.dumps(str(path), ensure_ascii=False)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("compiler", type=Path)
    parser.add_argument("--font", required=True, type=Path)
    parser.add_argument("--java", default="java")
    parser.add_argument("--python", type=Path, default=Path(sys.executable))
    args = parser.parse_args()
    with TemporaryDirectory(prefix="bhash-inline-chart-") as directory:
        root = Path(directory)
        source = root / "sales.xlsx"
        make_input(source)
        spec = root / "bhash"
        spec.mkdir()
        source_path = str(Path(__file__).resolve().parent)
        inherited_path = os.environ.get("PYTHONPATH")
        if inherited_path:
            source_path += os.pathsep + inherited_path
        (spec / "kernel.json").write_text(json.dumps({
            "argv": [sys.executable, "-m", "bhash_jupyter.kernel", "-f", "{connection_file}",
                     "--BhashKernel.compiler=" + str(args.compiler.resolve()), "--BhashKernel.java=" + args.java],
            "display_name": "Bhash", "language": "bhash",
            "env": {"BHASH_PYTHON": str(args.python.resolve()), "MPLCONFIGDIR": str(root / "matplotlib"),
                    "JDK_JAVA_OPTIONS": "-Dbhash.python.timeoutMillis=60000", "PYTHONPATH": source_path},
        }), encoding="utf-8")
        manager = KernelManager(kernel_name="bhash", connection_file=str(root / "connection.json"),
                                kernel_spec_manager=KernelSpecManager(kernel_dirs=[directory]))
        manager.start_kernel()
        client = manager.client()
        client.start_channels()
        try:
            client.wait_for_ready(timeout=30)
            generated = Path(__file__).resolve().parents[2] / "src/test/resources/python/typed-wrappers/src/generated.bhash"
            execute(client, generated.read_text(encoding="utf-8"))
            execute(client, "स्थिर लिपिफल = पाइउदाहरण.वर्गमूल(९.०);")
            execute(client, "लिखो(लिपिफल);", streams="३.०\n")
            execute(client, "स्थिर लिपिमान = नया सूची<पूर्णांक>{३,१,२}; लिखो(जेसन.पाठबनाओ(पाइउदाहरण.क्रमित(लिपिमान, सत्य)));", streams="[3,2,1]\n")
            execute(client, 'पाइउदाहरण.वर्गमूल("nine");', status="error")
            execute(client, "स्थिर लिपिवस्तु = पाइउदाहरण.वस्तुबनाओ(१);")
            execute(client, "पाइउदाहरण.गिनतीरखो(लिपिवस्तु, ७); लिखो(पाइउदाहरण.गिनतीपाओ(लिपिवस्तु));", streams="७\n")
            execute(client, "पाइथनवस्तु.बंदकरो(लिपिवस्तु);")
            execute(client, "पाइउदाहरण.गिनतीपाओ(लिपिवस्तु);", status="error")
            execute(client, "आयात मानक.एक्सेल; आयात मानक.चित्रण; आयात मानक.पाइथनवस्तु; आयात मानक.पाइथन; आयात मानक.पाइथनबंधन;")
            declarations = {
                "सूचीबनाओ": dict(operation="construct", module="builtins", function="list", parameters=["json"], result="handle"),
                "वस्तुबनाओ": dict(operation="construct", module="types", function="SimpleNamespace",
                    parameters=[dict(name="data", type="handle"), dict(name="label", type="json")], result="handle"),
                "गुणपढ़ो": dict(operation="getattr", function="data", parameters=["handle"], result="handle"),
                "क्रमलगाओ": dict(operation="method", function="sort", parameters=["handle", dict(name="reverse", type="json")], result="json"),
                "प्रतिपढ़ो": dict(operation="method", function="copy", parameters=["handle"], result="json"),
                "नामलिखो": dict(operation="setattr", function="label", parameters=["handle", "json"], result="json"),
                "नामपढ़ो": dict(operation="getattr", function="label", parameters=["handle"], result="json"),
            }
            execute(client, "\n".join(f'स्थिर {name} = पाइथनबंधन.घोषितकरो({literal(json.dumps(spec))});'
                                      for name, spec in declarations.items()))
            execute(client, 'स्थिर आँकड़े = पाइथनबंधन.वस्तुपाओ(सूचीबनाओ, "[[3,1,2]]", नया सूची<पाइथनवस्तु>());')
            execute(client, 'स्थिर वस्तु = पाइथनबंधन.वस्तुपाओ(वस्तुबनाओ, "[\\"before\\"]", नया सूची<पाइथनवस्तु>{आँकड़े});')
            execute(client, 'स्थिर प्रति = पाइथनबंधन.वस्तुपाओ(गुणपढ़ो, "[]", नया सूची<पाइथनवस्तु>{वस्तु});')
            execute(client, 'पाइथनबंधन.पाठपाओ(क्रमलगाओ, "[true]", नया सूची<पाइथनवस्तु>{प्रति});')
            execute(client, 'पाइथनबंधन.पाठपाओ(नामलिखो, "[\\"after\\"]", नया सूची<पाइथनवस्तु>{वस्तु});')
            execute(client, 'लिखो(पाइथनबंधन.पाठपाओ(नामपढ़ो, "[]", नया सूची<पाइथनवस्तु>{वस्तु}));', streams='"after"\n')
            execute(client, 'पाइथनवस्तु.बंदकरो(आँकड़े); लिखो(पाइथनबंधन.पाठपाओ(प्रतिपढ़ो, "[]", नया सूची<पाइथनवस्तु>{प्रति}));', streams="[3,2,1]\n")
            execute(client, "पाइथनवस्तु.बंदकरो(प्रति); पाइथनवस्तु.बंदकरो(वस्तु);")
            execute(client, 'पाइथनबंधन.पाठपाओ(क्रमलगाओ, "[false]", नया सूची<पाइथनवस्तु>{प्रति});', status="error")
            execute(client, f'स्थिर तालिका = एक्सेल.पत्रकपढ़ो({literal(source)}, "बिक्री");')
            execute(client, 'एक्सेल.न्यूनतमचुनो(तालिका, "missing", ७.०);', status="error")
            execute(client, 'स्थिर चुनी = एक्सेल.न्यूनतमचुनो(तालिका, "राशि", ७.०);')
            execute(client, 'स्थिर सारांश = एक्सेल.समूहयोग(चुनी, "क्षेत्र", "राशि");')
            execute(client, f'एक्सेल.पुस्तिकालिखो(सारांश, {literal(root / "summary.xlsx")}, "सारांश");')
            verify_summary(root / "summary.xlsx")
            execute(client, "पाइथनवस्तु.बंदकरो(चुनी); पाइथनवस्तु.बंदकरो(तालिका);")
            execute(client, 'एक्सेल.न्यूनतमचुनो(तालिका, "राशि", ७.०);', status="error")
            chart = f'चित्रण.स्तंभदिखाओ(सारांश, "क्षेत्रवार बिक्री", {literal(args.font.resolve())});'
            images = []
            execute(client, chart, images=images)
            assert len(images) == 1
            with Image.open(BytesIO(b64decode(images[0], validate=True))) as image:
                assert image.format == "PNG" and image.size == (1152, 648)
                colors = {color: count for count, color in image.convert("RGB").getcolors(1152 * 648)}
                assert colors.get((54, 92, 141), 0) > 1000, "Missing blue bars"
            execute(client, chart, silent=True)
            execute(client, "पाइथनवस्तु.बंदकरो(सारांश);")
            execute(client, chart, status="error")
            kernel = psutil.Process(manager.provisioner.pid)
            python = next(child for child in kernel.children(recursive=True)
                          if any("b64decode" in arg for arg in child.cmdline()))
            busy = client.execute('लिखो("running"); पाइथन.आह्वान("time", "sleep", "[25]");')
            while True:
                message = client.get_iopub_msg(timeout=30)
                if (message["parent_header"].get("msg_id") == busy
                        and message["msg_type"] == "stream"):
                    assert "running" in message["content"]["text"]
                    break
            manager.restart_kernel()
            try:
                python.wait(timeout=5)
            except psutil.TimeoutExpired as error:
                raise AssertionError("Notebook Python worker survived restart") from error
            client.wait_for_ready(timeout=30)
            execute(client, "सारांश", status="error")
            execute(client, "वस्तु", status="error")
            execute(client, "पाइउदाहरण.वर्गमूल(९.०)", status="error")
            execute(client, "१ + २", expected="३")
        finally:
            client.stop_channels()
            manager.shutdown_kernel(now=True)
    print("PASS generated typed wrappers and Python objects across cells, pandas charts, release and restart")


if __name__ == "__main__":
    main()

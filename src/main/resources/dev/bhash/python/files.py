# SPDX-License-Identifier: Apache-2.0
"""Publish a complete output file without replacing an existing destination."""

import os
from pathlib import Path
from tempfile import NamedTemporaryFile


def _publish_file(destination, prefix, write):
    staging = None
    try:
        with NamedTemporaryFile(dir=destination.parent, prefix=prefix, delete=False) as file:
            staging = Path(file.name)
            write(file)
        if os.name == "nt":
            # Windows rename fails if the destination already exists.
            staging.rename(destination)
        else:
            os.link(staging, destination)
    finally:
        if staging is not None:
            staging.unlink(missing_ok=True)

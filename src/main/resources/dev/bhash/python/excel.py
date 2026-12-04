# SPDX-License-Identifier: Apache-2.0
"""Optional, local workbook operations for the Bhash CPython worker."""

from itertools import chain
from pathlib import Path


def _xlsx_path(value):
    path = Path(value)
    if path.suffix.lower() != ".xlsx":
        raise ValueError("Expected a local .xlsx workbook path")
    return path


def _dataframe(value):
    from pandas import DataFrame

    if not isinstance(value, DataFrame):
        raise TypeError("Expected a pandas DataFrame handle")
    return value


def _read_sheet(path, sheet):
    from pandas import read_excel

    # Opening the path ourselves keeps pandas from interpreting it as a URL.
    with _xlsx_path(path).open("rb") as source:
        return read_excel(source, sheet_name=sheet, engine="openpyxl",
                          keep_default_na=False, na_values=[""])


def _filter_minimum(value, column, minimum):
    from math import isfinite as finite
    from numpy import isfinite
    from pandas import to_numeric
    from pandas.api.types import is_datetime64_any_dtype, is_timedelta64_dtype

    frame = _dataframe(value)
    if isinstance(minimum, bool) or not isinstance(minimum, (int, float)) or not finite(minimum):
        raise ValueError("Expected a finite numeric minimum")
    values = frame[column]
    if is_datetime64_any_dtype(values.dtype) or is_timedelta64_dtype(values.dtype):
        raise ValueError("Expected a numeric column, not dates or durations")
    numbers = to_numeric(values, errors="raise").astype(float)
    if not isfinite(numbers.dropna()).all():
        raise ValueError("Filter values must be finite")
    # Preserve the original columns, values and row order; the new handle owns a copy.
    return frame.loc[numbers.notna() & (numbers >= minimum)].copy()


def _group_sum(value, group, amount):
    from numpy import isfinite
    from pandas import to_numeric

    frame = _dataframe(value)
    if group == amount:
        raise ValueError("Group and numeric columns must be different")
    columns = frame[[group, amount]].copy()
    columns[amount] = to_numeric(columns[amount], errors="raise").astype(float)
    summary = columns.groupby(group, sort=False, dropna=True)[amount].sum(min_count=1).reset_index()
    if not isfinite(columns[amount].dropna()).all() or not isfinite(summary[amount].dropna()).all():
        raise ValueError("Spreadsheet amounts and totals must be finite")
    return summary


def _write_sheet(value, path, sheet):
    from openpyxl import Workbook
    from pandas import isna

    destination = _xlsx_path(path)
    frame = _dataframe(value)
    if not 1 <= len(sheet) <= 31:
        raise ValueError("Excel sheet names must contain 1 to 31 characters")
    workbook = Workbook()
    try:
        worksheet = workbook.active
        worksheet.title = sheet
        for row_number, row in enumerate(
            chain([tuple(frame.columns)], frame.itertuples(index=False, name=None)), start=1
        ):
            for column_number, item in enumerate(row, start=1):
                cell = worksheet.cell(row_number, column_number, None if isna(item) else item)
                if isinstance(item, str):
                    cell.data_type = "s"
        _publish_file(destination, ".bhash-excel-", workbook.save)
    finally:
        workbook.close()


EXCEL_BINDINGS = {"read_sheet": _read_sheet, "filter_minimum": _filter_minimum,
                  "group_sum": _group_sum, "write_sheet": _write_sheet}

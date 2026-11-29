"""Source registry for the five Stage 1 NSE EOD sources.

Templates are tried in order. Keep URL changes isolated to this registry.
The first live Actions run after a URL change is the definitive reachability check.
"""
from dataclasses import dataclass
from typing import Tuple


@dataclass(frozen=True)
class SourceSpec:
    key: str
    display_name: str
    category: str
    url_templates: Tuple[str, ...]
    required_header_tokens: Tuple[str, ...]
    min_rows: int = 1
    is_zip: bool = True


SOURCES: Tuple[SourceSpec, ...] = (
    SourceSpec(
        key="cm_udiff",
        display_name="CM UDiFF Common Bhavcopy",
        category="cash",
        url_templates=(
            "https://nsearchives.nseindia.com/content/cm/BhavCopy_NSE_CM_0_0_0_{yyyymmdd}_F_0000.csv.zip",
        ),
        required_header_tokens=("TckrSymb", "ClsPric", "TtlTradgVol"),
        is_zip=True,
    ),
    SourceSpec(
        key="fo_udiff",
        display_name="FO UDiFF Common Bhavcopy",
        category="fno",
        url_templates=(
            "https://nsearchives.nseindia.com/content/fo/BhavCopy_NSE_FO_0_0_0_{yyyymmdd}_F_0000.csv.zip",
        ),
        required_header_tokens=("TckrSymb", "XpryDt", "StrkPric", "OptnTp", "OpnIntrst"),
        is_zip=True,
    ),
    SourceSpec(
        key="participant_oi",
        display_name="F&O Participant-wise Open Interest",
        category="participant",
        url_templates=(
            "https://nsearchives.nseindia.com/content/fo/fao_participant_oi_{ddmmyyyy}.csv",
            "https://nsearchives.nseindia.com/content/fo/faoparticipantwiseopeninterest{ddmmyyyy}.csv",
            "https://archives.nseindia.com/content/nsccl/fao_participant_oi_{ddmmyyyy}.csv",
        ),
        required_header_tokens=("Client Type", "Future Index Long"),
        is_zip=False,
    ),
    SourceSpec(
        key="full_bhavcopy",
        display_name="Full Bhavcopy (sec_bhavdata_full)",
        category="delivery",
        url_templates=(
            "https://nsearchives.nseindia.com/products/content/sec_bhavdata_full_{ddmmyyyy}.csv",
        ),
        required_header_tokens=("SYMBOL", "CLOSE_PRICE", "DELIV_QTY", "DELIV_PER"),
        is_zip=False,
    ),
    SourceSpec(
        key="security_deliverable",
        display_name="Security-wise Deliverable (MTO)",
        category="delivery",
        url_templates=(
            "https://nsearchives.nseindia.com/archives/equities/mto/MTO_{ddmmyyyy}.DAT",
        ),
        required_header_tokens=(),
        is_zip=False,
    ),
)

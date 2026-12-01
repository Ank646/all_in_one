"""
JSON Builder Module

Converts flat parameter dictionaries to nested JSON structures using path notation.

Path Notation Examples:
    "SelectionId"           -> {"SelectionId": "value"}
    "Rack.Name"             -> {"Rack": {"Name": "value"}}
    "TI_Carriers[0].Name"   -> {"TI_Carriers": [{"Name": "value"}]}
    "TI_Carriers[].Name"    -> (with list) {"TI_Carriers": [{"Name": "A"}, {"Name": "B"}]}
    "Container.Owner.Name"  -> {"Container": {"Owner": {"Name": "value"}}}
"""

import re
from typing import Any, Dict, List, Optional, Tuple
from dataclasses import dataclass


@dataclass
class PathSegment:
    """Represents a single segment in a path."""
    name: str
    is_array: bool = False
    array_index: Optional[int] = None  # None means [] (spread), int means [N]


class JSONBuilder:
    """
    Builds nested JSON from flat parameters using path notation.
    """

    # Regex to parse path segments like "Name", "Items[0]", "Items[]"
    SEGMENT_PATTERN = re.compile(r'^([a-zA-Z_][a-zA-Z0-9_]*)(?:\[(\d*)\])?$')

    def __init__(self):
        pass

    def parse_path(self, path: str) -> List[PathSegment]:
        """
        Parse a path string into a list of PathSegments.

        Args:
            path: Path like "Rack.Name" or "TI_Carriers[0].Name"

        Returns:
            List of PathSegment objects

        Raises:
            ValueError: If path has invalid syntax
        """
        if not path:
            raise ValueError("Path cannot be empty")

        segments = []
        parts = path.split('.')

        for part in parts:
            match = self.SEGMENT_PATTERN.match(part)
            if not match:
                raise ValueError(f"Invalid path segment: '{part}'")

            name = match.group(1)
            index_str = match.group(2)

            if index_str is not None:
                # Has brackets
                if index_str == '':
                    # Empty brackets [] - spread operator
                    segments.append(PathSegment(name=name, is_array=True, array_index=None))
                else:
                    # Specific index [N]
                    segments.append(PathSegment(name=name, is_array=True, array_index=int(index_str)))
            else:
                # No brackets - simple field
                segments.append(PathSegment(name=name, is_array=False))

        return segments

    def set_value_at_path(
        self,
        result: Dict,
        segments: List[PathSegment],
        value: Any,
        segment_index: int = 0
    ) -> None:
        """
        Recursively set a value at the path specified by segments.

        Args:
            result: The dictionary being built
            segments: List of path segments
            value: The value to set
            segment_index: Current position in segments list
        """
        if segment_index >= len(segments):
            return

        segment = segments[segment_index]
        is_last = segment_index == len(segments) - 1

        if segment.is_array:
            # Ensure the field is a list
            if segment.name not in result:
                result[segment.name] = []
            elif not isinstance(result[segment.name], list):
                raise ValueError(f"Expected list at '{segment.name}', got {type(result[segment.name])}")

            array = result[segment.name]

            if segment.array_index is None:
                # Spread operator [] - value should be a list
                if is_last:
                    # Terminal: spread list values into array items
                    if isinstance(value, list):
                        # Each value becomes an item (or gets nested if more segments)
                        # But since this is last, we're at terminal - create simple objects
                        # This handles TI_Carriers[].Name with ["A", "B"] -> [{"Name": "A"}, {"Name": "B"}]
                        # But wait, there are no more segments after [], so this is a special case
                        # Actually if [] is last and it's "TI_Carriers[]", we'd set the array directly
                        # But with "TI_Carriers[].Name", [] is not last - .Name is
                        # So we only hit this branch if pattern is like "Items[]" (no .Something after)
                        if isinstance(value, list):
                            result[segment.name] = value
                        else:
                            result[segment.name].append(value)
                    else:
                        result[segment.name].append(value)
                else:
                    # More segments after [] - spread values into objects
                    if isinstance(value, list):
                        for item_value in value:
                            item = {}
                            self.set_value_at_path(item, segments, item_value, segment_index + 1)
                            array.append(item)
                    else:
                        # Single value but spread operator - wrap in one object
                        item = {}
                        self.set_value_at_path(item, segments, value, segment_index + 1)
                        array.append(item)
            else:
                # Specific index [N]
                # Extend array if needed
                while len(array) <= segment.array_index:
                    array.append({})

                if is_last:
                    array[segment.array_index] = value
                else:
                    if not isinstance(array[segment.array_index], dict):
                        array[segment.array_index] = {}
                    self.set_value_at_path(array[segment.array_index], segments, value, segment_index + 1)

        else:
            # Regular field
            if is_last:
                result[segment.name] = value
            else:
                if segment.name not in result:
                    result[segment.name] = {}
                elif not isinstance(result[segment.name], dict):
                    raise ValueError(f"Expected dict at '{segment.name}', got {type(result[segment.name])}")
                self.set_value_at_path(result[segment.name], segments, value, segment_index + 1)

    def build_json(
        self,
        params: Dict[str, Any],
        param_definitions: List[Dict],
        extra_fields: Optional[Dict] = None
    ) -> Dict:
        """
        Build a complete JSON object from parameters and definitions.

        Args:
            params: Flat dictionary of parameter values {"rack_name": "R1", ...}
            param_definitions: List of param definitions with 'name' and 'path'
            extra_fields: Optional extra fields to deep-merge into result

        Returns:
            Nested JSON dictionary ready for API call
        """
        result = {}

        # Build path lookup
        path_by_name = {p['name']: p['path'] for p in param_definitions}

        # Process each provided parameter
        for param_name, value in params.items():
            if param_name not in path_by_name:
                # Unknown parameter - skip (will be handled as extra)
                continue

            path = path_by_name[param_name]
            segments = self.parse_path(path)
            self.set_value_at_path(result, segments, value)

        # Deep merge extra fields if provided
        if extra_fields:
            result = self.deep_merge(result, extra_fields)

        return result

    def deep_merge(self, base: Dict, overlay: Dict) -> Dict:
        """
        Deep merge overlay into base, returning new dict.

        - Dict values are recursively merged
        - List values from overlay replace base
        - Scalar values from overlay replace base
        """
        result = dict(base)

        for key, value in overlay.items():
            if key in result and isinstance(result[key], dict) and isinstance(value, dict):
                result[key] = self.deep_merge(result[key], value)
            else:
                result[key] = value

        return result

    def extract_params_from_json(
        self,
        json_data: Dict,
        prefix: str = ""
    ) -> List[Tuple[str, str, Any]]:
        """
        Extract parameter paths and values from a JSON object.

        Used for learning: given a JSON, figure out what params produced it.

        Args:
            json_data: The JSON object to analyze
            prefix: Current path prefix (for recursion)

        Returns:
            List of (param_name, path, value) tuples
        """
        results = []

        for key, value in json_data.items():
            current_path = f"{prefix}.{key}" if prefix else key

            if isinstance(value, dict):
                # Recurse into nested dict
                results.extend(self.extract_params_from_json(value, current_path))
            elif isinstance(value, list):
                if len(value) > 0 and isinstance(value[0], dict):
                    # List of objects - find common keys
                    if len(value) == 1:
                        # Single item - use [0] notation
                        item = value[0]
                        for item_key, item_value in item.items():
                            item_path = f"{current_path}[0].{item_key}"
                            if isinstance(item_value, dict):
                                results.extend(self.extract_params_from_json(
                                    {item_key: item_value},
                                    f"{current_path}[0]"
                                ))
                            else:
                                param_name = self._path_to_param_name(item_path)
                                results.append((param_name, item_path, item_value))
                    else:
                        # Multiple items - use [] notation for spread
                        # Collect values for common keys
                        common_keys = set(value[0].keys())
                        for item in value[1:]:
                            common_keys &= set(item.keys())

                        for item_key in common_keys:
                            values = [item[item_key] for item in value]
                            item_path = f"{current_path}[].{item_key}"
                            param_name = self._path_to_param_name(item_path)
                            results.append((param_name, item_path, values))
                else:
                    # Simple list
                    param_name = self._path_to_param_name(current_path)
                    results.append((param_name, current_path, value))
            else:
                # Scalar value
                param_name = self._path_to_param_name(current_path)
                results.append((param_name, current_path, value))

        return results

    def _path_to_param_name(self, path: str) -> str:
        """
        Convert a path to a snake_case parameter name.

        Examples:
            "SelectionId" -> "selection_id"
            "Rack.Name" -> "rack_name"
            "TI_Carriers[0].Name" -> "carrier_name"
            "TI_Carriers[].Name" -> "carriers"
        """
        # Remove array notation
        clean = re.sub(r'\[\d*\]', '', path)

        # Get the last segment
        parts = clean.split('.')
        last_part = parts[-1] if parts else path

        # Convert to snake_case
        # Insert underscore before uppercase letters, then lowercase
        snake = re.sub(r'(?<!^)(?=[A-Z])', '_', last_part).lower()

        # Handle TI_ prefix
        if snake.startswith('ti_'):
            snake = snake[3:]

        # If path has [] (spread), pluralize if not already
        if '[]' in path and not snake.endswith('s'):
            snake += 's'

        return snake

    def infer_param_type(self, value: Any) -> str:
        """Infer parameter type from value."""
        if isinstance(value, list):
            return "list"
        elif isinstance(value, dict):
            return "object"
        elif isinstance(value, bool):
            return "boolean"
        elif isinstance(value, int):
            return "integer"
        elif isinstance(value, float):
            return "number"
        else:
            return "string"

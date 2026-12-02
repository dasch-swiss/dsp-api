#!/usr/bin/env python3
import os
import sys
import tempfile
import unittest

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import check_permission_set_rendering as lint  # noqa: E402


class CheckPermissionSetRenderingTest(unittest.TestCase):
    def setUp(self):
        self._tmp = tempfile.TemporaryDirectory()
        self.root = self._tmp.name

    def tearDown(self):
        self._tmp.cleanup()

    def _source(self, body, name="A.scala"):
        path = os.path.join(self.root, "m/src/main/scala", name)
        os.makedirs(os.path.dirname(path), exist_ok=True)
        with open(path, "w", encoding="utf-8") as f:
            f.write(body)
        return path

    def test_grant_predicate_fails(self):
        path = self._source('val p = "grantsView"\n')
        errors = lint.check([path], set())
        self.assertEqual(len(errors), 1, errors)
        self.assertIn(f"{path}:1:", errors[0])

    def test_set_class_and_namespace_fail(self):
        path = self._source('a("knora-base#PermissionSet")\nb("permissionsets/v1/x")\n')
        self.assertEqual(len(lint.check([path], set())), 2)

    def test_allowlisted_file_passes(self):
        path = self._source('val p = "grantsView"\n')
        self.assertEqual(lint.check([path], {path}), [])

    def test_scala_constant_name_passes(self):
        path = self._source("val p = KnoraBase.GrantsView\n")
        self.assertEqual(lint.check([path], set()), [])

    def test_has_permissions_write_fails_in_each_spelling(self):
        for body in (
            "q(KnoraBase.HasPermissions)\n",
            "q(KB.hasPermissions)\n",
            'sparql"$v knora-base:hasPermissions $p ."\n',
            'iri("http://www.knora.org/ontology/knora-base#hasPermissions")\n',
        ):
            path = self._source(body)
            errors = lint.check_writes([path], set())
            self.assertEqual(len(errors), 1, (body, errors))
            self.assertIn(f"{path}:1:", errors[0])

    def test_allowlisted_writer_passes(self):
        path = self._source("q(KnoraBase.HasPermissions)\n")
        self.assertEqual(lint.check_writes([path], {path}), [])

    def test_has_permission_set_link_is_not_a_write(self):
        path = self._source("q(KnoraBase.HasPermissionSet)\nq(KB.hasPermissionSet)\n")
        self.assertEqual(lint.check_writes([path], set()), [])

    def test_failure_message_names_the_link(self):
        self.assertIn("hasPermissionSet link", lint.WRITE_MESSAGE)
        self.assertIn("hasPermissionSet link", lint.HINT)


if __name__ == "__main__":
    unittest.main()

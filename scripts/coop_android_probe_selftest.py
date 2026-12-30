"""Receipt-only regression checks; no device or game process accessed."""
import subprocess
import unittest
from coop_android_device_smoke import read_device_proof, parse_receipt

class ProofTest(unittest.TestCase):
    def test_absent_file_is_pending_not_a_receipt(self):
        calls=[]
        def device(*args,**kwargs):
            calls.append(args)
            # Simulate shell v2 reporting missing path. A legacy exec-out cat
            # could instead return status zero with a shell error on stdout.
            if args[0]=="shell":return subprocess.CompletedProcess(args,1,b"",b"")
            return subprocess.CompletedProcess(args,0,b"cat: file missing",b"")
        self.assertIsNone(read_device_proof(device,"example.game.indev","ready"))
        self.assertEqual(len(calls),1)

    def test_present_receipt_and_png(self):
        def device(*args,**kwargs):
            if args[0]=="shell":return subprocess.CompletedProcess(args,0,b"",b"")
            content=b"41,42" if args[-1].endswith("ready") else b"\x89PNG\r\n\x1a\n"
            return subprocess.CompletedProcess(args,0,content,b"")
        self.assertEqual(parse_receipt("ready",read_device_proof(device,"example.game.indev","ready")),"41,42")
        self.assertTrue(read_device_proof(device,"example.game.indev","gameplay.png").startswith(b"\x89PNG"))

    def test_malformed_proof_cannot_be_game_observation(self):
        for content in (b"",b"cat: missing",b"run-as: refused",b"0,1,2"):
            with self.assertRaises(AssertionError): parse_receipt("ready",content)
        self.assertEqual(parse_receipt("done",b"1,20,22"),"1,20,22")
        with self.assertRaises(AssertionError):parse_receipt("done",b"2,20,22")

    def test_present_but_failed_transport(self):
        def device(*args,**kwargs):
            return subprocess.CompletedProcess(args,0 if args[0]=="shell" else 1,b"",b"")
        with self.assertRaises(RuntimeError):read_device_proof(device,"example.game.indev","done")
        with self.assertRaises(ValueError):read_device_proof(device,"example.game.indev","../preferences")
if __name__=="__main__":unittest.main()

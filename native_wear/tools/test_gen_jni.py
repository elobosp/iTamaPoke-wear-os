import os
import sys
import unittest

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gen_jni  # noqa: E402

SAMPLE = '''
extern "C" {
EMSCRIPTEN_KEEPALIVE int tp_level() { return gPet.level(); }
EMSCRIPTEN_KEEPALIVE
const char *tp_name() {
  static std::string out;
  return out.c_str();
}
EMSCRIPTEN_KEEPALIVE void tp_choose_starter(int dex) { gPet.chooseStarter(dex); }
EMSCRIPTEN_KEEPALIVE void tp_tick(uint32_t nowMs) {}
EMSCRIPTEN_KEEPALIVE float tp_progress() { return 0; }
EMSCRIPTEN_KEEPALIVE uint8_t tp_language() { return 0; }
EMSCRIPTEN_KEEPALIVE void tp_rename(const char *name) {}
// EMSCRIPTEN_KEEPALIVE int tp_commented_out() { return 1; }
EMSCRIPTEN_KEEPALIVE uint8_t *tp_export_ptr() { return 0; }
EMSCRIPTEN_KEEPALIVE
void tp_import_state(const uint8_t *data, int len) {}
}
'''


def sigs():
    return {s.name: s for s in gen_jni.parse_signatures(SAMPLE)}


class ParseTest(unittest.TestCase):
    def test_parses_int_return(self):
        self.assertEqual(sigs()["tp_level"].ret, "int")
        self.assertEqual(sigs()["tp_level"].params, [])

    def test_parses_const_char_return(self):
        self.assertEqual(sigs()["tp_name"].ret, "const char *")

    def test_parses_void_with_int_arg(self):
        s = sigs()["tp_choose_starter"]
        self.assertEqual((s.ret, s.params), ("void", [("int", "dex")]))

    def test_parses_multiline_signature(self):
        self.assertIn("tp_name", sigs())

    def test_ignores_commented_out_exports(self):
        self.assertNotIn("tp_commented_out", sigs())

    def test_skips_pointer_param_functions(self):
        self.assertNotIn("tp_import_state", sigs())
        self.assertNotIn("tp_export_ptr", sigs())

    def test_duplicate_names_are_an_error(self):
        with self.assertRaises(ValueError):
            gen_jni.render_kotlin(gen_jni.parse_signatures(SAMPLE + SAMPLE))


class OutputTest(unittest.TestCase):
    def test_kotlin_decl_types(self):
        out = gen_jni.render_kotlin(gen_jni.parse_signatures(SAMPLE))
        for line in (
            "external fun tp_level(): Int",
            "external fun tp_name(): String",
            "external fun tp_choose_starter(dex: Int)",
            "external fun tp_tick(nowMs: Int)",
            "external fun tp_progress(): Float",
            "external fun tp_language(): Int",
            "external fun tp_rename(name: String)",
        ):
            self.assertIn("    " + line + "\n", out)

    def test_jni_name_escapes_underscores(self):
        self.assertEqual(gen_jni.jni_name("tp_choose_starter"),
                         "Java_com_itamapoke_wear_core_Core_tp_1choose_1starter")

    def test_generated_cpp_declares_core_functions_with_c_linkage(self):
        out = gen_jni.render_cpp(gen_jni.parse_signatures(SAMPLE))
        self.assertIn("void tp_choose_starter(int dex);", out)
        self.assertIn("uint8_t tp_language();", out)

    def test_generated_cpp_marshals_strings(self):
        out = gen_jni.render_cpp(gen_jni.parse_signatures(SAMPLE))
        self.assertIn("return newString(env, tp_name());", out)
        self.assertIn("GetStringUTFChars(name,", out)
        self.assertIn("ReleaseStringUTFChars(name,", out)

    def test_generated_cpp_casts_numbers(self):
        out = gen_jni.render_cpp(gen_jni.parse_signatures(SAMPLE))
        self.assertIn("tp_tick(static_cast<uint32_t>(nowMs));", out)
        self.assertIn("return static_cast<jint>(tp_language());", out)


if __name__ == "__main__":
    unittest.main()

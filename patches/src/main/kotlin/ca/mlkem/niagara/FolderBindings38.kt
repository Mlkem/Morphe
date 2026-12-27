package ca.mlkem.niagara

import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.BytecodePatchContext
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod
import app.morphe.patcher.util.proxy.mutableTypes.encodedValue.MutableStringEncodedValue
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction21c
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction31c
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.StringReference
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableStringReference
import com.android.tools.smali.dexlib2.rewriter.DexRewriter
import com.android.tools.smali.dexlib2.rewriter.Rewriter
import com.android.tools.smali.dexlib2.rewriter.RewriterModule
import com.android.tools.smali.dexlib2.rewriter.Rewriters

// Each table maps the original folder extension names to one signed host release.
private val names38 = mapOf(
    "BLDdEWAqgmSgtBKrBHAE" to "QwycTnmqIXeO",
    "C07CQRD69zoXzbLCDIVboCy" to "cOUepaqoCwdpQ3WMzlfE",
    "CGIzpDMt4IosrEXJSXs" to "qQBAU7HuMrVPSgayqWoBLfEecU1",
    "DXrRefnGncAQzaLktSL" to "Q3bnrxmuw0MyHkrTbG4qWka1VHEta",
    "DwJZVMROBU3p2KDNJ9D" to "ibopRHvShRr",
    "F0o2ptD8ZHQLbx1bWQj" to "vLXYqr2VtCdQMDnwb18nZ",
    "F0zsLmDyNP46xTEokim0" to "gZnEFT4olbgmdW9GsJsZ8Rtgt",
    "H6XY97VfBd" to "fIHXZv2QPUgck0PCIrmZ",
    "I60ZWJ2JJQswp5ncJqdmpckTw" to "byrQ92rdKHamID",
    "JEUXUvcuL2jZkaA3lVI" to "riw9K7uUDELOxXxxGV3FkJLWfGF0o",
    "JgVnxRSDpXD" to "XyCsdNkkV1JIZgr415mfPLNRWTSnv",
    "L9Z5UBTfh8XASMAYBb" to "Mp48tfHH45TRNN7q3taBNtTIbX",
    "Oi8EEimW6PCnY9wobOiEmnRL" to "AbYJNFs7IKqvj3nZCx",
    "QkO0iYBXnHfGs" to "Idx11cNZ15",
    "R22npmuNnAlm" to "iSa8x0kNKx4CyO",
    "RIsor1V85WbjA" to "dlnLGgN7V3NHx",
    "S3wX241M0r7dtme" to "y833T8FAZJrMmjtJpqh2fjTSEP",
    "SVteKkH3agn3HfStY" to "wIiLYFStqiVjkwQ2jkReFh5",
    "T6TlZjUmR83SSjbLrA" to "X5qXlcTlmn4J8sVL8OP0",
    "UmorjzOdXluhk2" to "T3aZigmfOFNniS",
    "X8JK6Afqhu3Jnzb1WcuD" to "G2uNuZFGAq330JCbkgSue0Eoc",
    "XsWJYGAdKRv0cKLyNiHqk" to "GjY3bciiZkrikcwma3O1HZQM",
    "XxI9Vaz7yJV4E1n" to "A7HmuGBTC5du5",
    "bU2em0LRuS4u53QWXuuK" to "fcPvWmrMoDP64zObF",
    "cZSAj6Yk6k2hoQSAAr0pYx9S" to "zCM9phr7ANFBSI7Ej2cepNte8R",
    "dumwb6g03n1L1jCMzP9" to "fmAiDqZDHOKD",
    "e7kYwfpmdAKwqffy3DHfqSmX" to "IdZUlMXZV6Pp17XJ",
    "fkQ3p3udaQCrDLpFpQUM2PoTI" to "nYF0Q20VEueMsVhiDAHpC0C2vC",
    "fu2rtCCigf7Xb3nmMK7yTDWm" to "qQBAU7HuMrVPSgayqWoBLfEecU1",
    "i31xkztVRqgXM6VmkhJG3j1ad1OM" to "dAqlsNOBOcwBdqab2iL3pe",
    "jKmfyue9uxluWGPwaMZ" to "w0Of3iHk9u1wXxNMpQ2n",
    "kHCf7TXmMVX5vxaPS" to "yv8z4WHNnu1DEpp3BRv",
    "mRNWiSrsK565ZtCunmotpr" to "Omlv6gqc9Ki1HbdchbC5",
    "n4PP3LbBEB9lzb" to "CLAHPnl0Mfc0",
    "naks8ZxpaWirE" to "Qqn68ODSFrckn",
    "oQcyEm0ip6kPEdWWSQwBH1uEgiSl" to "VxFhRqLQmbe5Bce1TvTMwp8FL",
    "qBlsmBnzmgtZe0gU3u2b" to "B9ZYK85o3JvPks7of8tnbXtcon3IV",
    "qsNmvj5VLDnsPcq4Ge" to "FdG6xMzPSaymcSpktNphRSSpiuQd",
    "rNimljjbL3" to "tmvaFiZ3YIQF7MAEfYHiQR52ffC",
    "rkhpNkl4D1" to "Il9nLZSTco0tqHmWDubcE1UH7VJH",
    "rlRt8GlCrM" to "n6uNXBrqRs",
    "rvL0E3ZQVo9XE" to "qjjbIJb2CWNHP04",
    "u6kWpMmoNHeAi5BeY9jj" to "MLuTVTFYGaFVhG2P3nBbsnJ",
    "uP3MjWikAhbpaogvi8rIfV8OZg4pk" to "VJE51uPIoecJiKg0wuKHpmyliYfu",
    "uXEn98dBZyHFNcs4SNt" to "P7sI5PMvmtbovH",
    "vWXwYhWM2HZN" to "Gt2e7OqBn9CvfhW",
    "wU9F7hXH2h8KnHbCWy3Orm8APDQD" to "rec5jPG3hf0fg",
    "wf4rpUdaEtZBdN8GZLUNU8T" to "lE6UZd757mQ7jLFMxhLt7O",
    "zb6WeGAkeFk01GxkRZTwjyHAD" to "IBBjpPjEftvXVuLDO3",
)
private val names39 = mapOf(
    "BLDdEWAqgmSgtBKrBHAE" to "F5YNzw9h6OT13LiB7X1AWC",
    "C07CQRD69zoXzbLCDIVboCy" to "D1RZGwuH70yIq2Qgjbqo2u",
    "CGIzpDMt4IosrEXJSXs" to "Br3Cev25Q7d8f1Am5qcanyySpy",
    "DXrRefnGncAQzaLktSL" to "ndqyc4oxwA3BYaAMzL",
    "DwJZVMROBU3p2KDNJ9D" to "P5M7op6vNPy7KChvW",
    "F0o2ptD8ZHQLbx1bWQj" to "Q1cCiJmC8HtvN",
    "F0zsLmDyNP46xTEokim0" to "hTzdC1mLeeUGU0lUQZ",
    "H6XY97VfBd" to "ag8WTHopPRdxHO8IS40VfAXdoS",
    "I60ZWJ2JJQswp5ncJqdmpckTw" to "qBmc6XWnRNeBg0",
    "JEUXUvcuL2jZkaA3lVI" to "TU34xUN2nLsTSla",
    "JgVnxRSDpXD" to "ykN5W2LB4l5",
    "L9Z5UBTfh8XASMAYBb" to "XOSX1MBUj1ZIzW",
    "Oi8EEimW6PCnY9wobOiEmnRL" to "e3hBPAjqs7",
    "QkO0iYBXnHfGs" to "uVRhIfvQNmY",
    "R22npmuNnAlm" to "dUxQfoSOduWl7TMAjvjdg9sq",
    "RIsor1V85WbjA" to "sB9vcwJ3leZrkXGPumbHC",
    "S3wX241M0r7dtme" to "hABfcSjH7Gd4VvDKF1oB",
    "SVteKkH3agn3HfStY" to "VmtWu34qpYfM",
    "T6TlZjUmR83SSjbLrA" to "vk4zxoGqdJEEKPKhb9qKOAC",
    "UmorjzOdXluhk2" to "IFLD1qeGGFwZx5YNqHIFKRallE",
    "X8JK6Afqhu3Jnzb1WcuD" to "kjutXp3xoqj9v7l",
    "XsWJYGAdKRv0cKLyNiHqk" to "bJ1YVtXYcrNYx7Q5uBZofSKJaWsd",
    "XxI9Vaz7yJV4E1n" to "swREuCQddweVSpq3500DPrc",
    "bU2em0LRuS4u53QWXuuK" to "xXETgthW7BCQwWUA7fTM8hv2AsgJa",
    "cZSAj6Yk6k2hoQSAAr0pYx9S" to "vp6WQue8jvbOw",
    "dumwb6g03n1L1jCMzP9" to "CVk2RL2cv8XMyvsxtc76fCcn",
    "e7kYwfpmdAKwqffy3DHfqSmX" to "OzzD4kHTZ3GQW9q5krL",
    "fkQ3p3udaQCrDLpFpQUM2PoTI" to "fbYx3zV0ISaqojG",
    "fu2rtCCigf7Xb3nmMK7yTDWm" to "Br3Cev25Q7d8f1Am5qcanyySpy",
    "i31xkztVRqgXM6VmkhJG3j1ad1OM" to "hNAqVksS9ZOZ3L5wJi5pcqXB504JD",
    "jKmfyue9uxluWGPwaMZ" to "l6SF4ujoiXveW",
    "kHCf7TXmMVX5vxaPS" to "WVF07OSSVzFSdKd8iM3HlE",
    "mRNWiSrsK565ZtCunmotpr" to "jyDKCfXQjOyH",
    "n4PP3LbBEB9lzb" to "lVRTZkufxufVJiIBJuEkb7a4KFe0",
    "naks8ZxpaWirE" to "pjQisL2N2t",
    "oQcyEm0ip6kPEdWWSQwBH1uEgiSl" to "c1S0XwGNKCIlOl4D",
    "qBlsmBnzmgtZe0gU3u2b" to "JCqii6JDK9yGAkw",
    "qsNmvj5VLDnsPcq4Ge" to "SXY0ZyEdzqENh",
    "rNimljjbL3" to "GY6UUxPTegIYX",
    "rkhpNkl4D1" to "U7jH06DMrqjf561W7O",
    "rlRt8GlCrM" to "GJSFscRjvehb",
    "rvL0E3ZQVo9XE" to "hIT6lSi579RNkOxS2OdvEktoN",
    "u6kWpMmoNHeAi5BeY9jj" to "fThmJaPMHcDAqONuuPRjr",
    "uP3MjWikAhbpaogvi8rIfV8OZg4pk" to "zPhBZvc6VO2PXx",
    "uXEn98dBZyHFNcs4SNt" to "w4WGCoktdFYv3",
    "vWXwYhWM2HZN" to "fiZMauRwmR6",
    "wU9F7hXH2h8KnHbCWy3Orm8APDQD" to "SpWYC4L2vCogT1eKVu338ljfj",
    "wf4rpUdaEtZBdN8GZLUNU8T" to "rx61KFw4gCDChNH8DbZSl4",
    "zb6WeGAkeFk01GxkRZTwjyHAD" to "iJIAAuVzJo9UdDTFoRcd",
)

private val names40 = mapOf(
    "BLDdEWAqgmSgtBKrBHAE" to "HhOrfXl6ssk5jsBTZo7",
    "C07CQRD69zoXzbLCDIVboCy" to "NVWQvD8H2vJcbyV7SixvZuivwhwJ",
    "CGIzpDMt4IosrEXJSXs" to "h2x83uHUmFV6",
    "DXrRefnGncAQzaLktSL" to "qWLvknHPTgigc4oOqvMO4t49g36",
    "DwJZVMROBU3p2KDNJ9D" to "oeyCZl0b08TfSDqdHSFIOQg",
    "F0o2ptD8ZHQLbx1bWQj" to "Sgjau53mADAPvV6zVy3PjEAw",
    "F0zsLmDyNP46xTEokim0" to "SwIPupdz02qZhJFBo990",
    "H6XY97VfBd" to "DgyN9lnKtoT6hEa",
    "I60ZWJ2JJQswp5ncJqdmpckTw" to "jCuqD6hCiDGlVAniIxMz1mo",
    "JEUXUvcuL2jZkaA3lVI" to "nLtvUKTLD6Vy",
    "JgVnxRSDpXD" to "iWtqNgLAMy87syTfheLcgW7FJA",
    "L9Z5UBTfh8XASMAYBb" to "HppBWM4HaruFCW9tnH74Z7a",
    "Oi8EEimW6PCnY9wobOiEmnRL" to "Qp0nBYJwFjZYZ",
    "QkO0iYBXnHfGs" to "eSJGrvKPBPitfKIQMS3pC",
    "R22npmuNnAlm" to "yvDYRE8RFSS00l",
    "RIsor1V85WbjA" to "jzBRQYMJd67zEEjDNkHlcJRDjXM",
    "S3wX241M0r7dtme" to "GOH1h0KtRtc1MgKsPjOORsh91i",
    "SVteKkH3agn3HfStY" to "tXImttBL8a6bpJjmBqBF55iDjBMc",
    "T6TlZjUmR83SSjbLrA" to "YKf3MnZC0GhTAGJPm6cog5iG",
    "UmorjzOdXluhk2" to "aHm79zCOqEup0",
    "X8JK6Afqhu3Jnzb1WcuD" to "sdjM91oI9CDKgH4Vbcs",
    "XsWJYGAdKRv0cKLyNiHqk" to "IvFeSsnXDosPH9fNYr9A191IO3VR",
    "XxI9Vaz7yJV4E1n" to "jdB8DaXeII",
    "bU2em0LRuS4u53QWXuuK" to "J3garr9FyiOnXrO",
    "cZSAj6Yk6k2hoQSAAr0pYx9S" to "zUHA7GOuuHRE",
    "dumwb6g03n1L1jCMzP9" to "fTPqC5whaMCY2",
    "e7kYwfpmdAKwqffy3DHfqSmX" to "olZa74Kz3ydE1SHYlu0uQ1dY",
    "fkQ3p3udaQCrDLpFpQUM2PoTI" to "a1UfWX6EIsF3GBsF",
    "fu2rtCCigf7Xb3nmMK7yTDWm" to "qco27BdI3wbl",
    "i31xkztVRqgXM6VmkhJG3j1ad1OM" to "j2WwaX5R2WwdL",
    "jKmfyue9uxluWGPwaMZ" to "adVlCMPaphXO",
    "kHCf7TXmMVX5vxaPS" to "MvWg2UJfvpqZ1TQACM1oNW7w1gG",
    "mRNWiSrsK565ZtCunmotpr" to "yVwm69mGYGmqAWcp",
    "n4PP3LbBEB9lzb" to "Eq7Xrbi4dTeMmuldg72xXs2YFv7g",
    "naks8ZxpaWirE" to "ns5iRMrraeYoKbqhPCj41AE2Pg",
    "oQcyEm0ip6kPEdWWSQwBH1uEgiSl" to "CCnAmRb9aMZywjd0j4iikGp",
    "qBlsmBnzmgtZe0gU3u2b" to "WKWcZn0V1Mj6IBWjoxV7rX",
    "qsNmvj5VLDnsPcq4Ge" to "Z4zNZI2x9eHgzRlperD5hluS",
    "rNimljjbL3" to "mes4Vat1ymKaWQzpBHUn85btsVa",
    "rkhpNkl4D1" to "bGYfEVZdsCJ8crKdUheYBk",
    "rlRt8GlCrM" to "UVqjpZs74ImcUBC6MubvRp",
    "rvL0E3ZQVo9XE" to "gVEU20T8RT3JgMDutCsqKSrfKV",
    "u6kWpMmoNHeAi5BeY9jj" to "lFG7pjbStF",
    "uP3MjWikAhbpaogvi8rIfV8OZg4pk" to "hDwx6njjQ8zMYlfRVZNs",
    "uXEn98dBZyHFNcs4SNt" to "EzVhw1ShBcPosDl6ukTNb",
    "vWXwYhWM2HZN" to "XYRH1wYyjhHEAaRrJynST",
    "wU9F7hXH2h8KnHbCWy3Orm8APDQD" to "KwCUVp3SDyjBJ8NL",
    "wf4rpUdaEtZBdN8GZLUNU8T" to "zgaWaef27g7KbhE5VlTZ2svOH",
    "zb6WeGAkeFk01GxkRZTwjyHAD" to "Ajb4YGGS4jfP",
)

private val names41 = mapOf(
    "BLDdEWAqgmSgtBKrBHAE" to "I0gLolZ4NodNKmi27zM0z3",
    "C07CQRD69zoXzbLCDIVboCy" to "rVRWxZPpRPgx4mN",
    "CGIzpDMt4IosrEXJSXs" to "mqmtd1Z1vCEyQEi",
    "DXrRefnGncAQzaLktSL" to "ShF31MM9nQwX",
    "DwJZVMROBU3p2KDNJ9D" to "dnLVVFpt2bzFMQcpVLUyo",
    "F0o2ptD8ZHQLbx1bWQj" to "VcDJwmJkO2W3srczE9mj1W",
    "F0zsLmDyNP46xTEokim0" to "t2hHwIdlyEfYI",
    "H6XY97VfBd" to "vYZGapo8XPlufAK3a6gid1VR",
    "I60ZWJ2JJQswp5ncJqdmpckTw" to "Q6GjcLBpinVK3HfBz4rObUbRjw",
    "JEUXUvcuL2jZkaA3lVI" to "Rj39o3Ai9Xut8UDZT",
    "JgVnxRSDpXD" to "cZ1AmzSAMv3SsPu4Ou3",
    "L9Z5UBTfh8XASMAYBb" to "ROvDWBOYMpS09leWSfLw",
    "Oi8EEimW6PCnY9wobOiEmnRL" to "le5Ta7KOrbhw",
    "QkO0iYBXnHfGs" to "DAfntlELqVGt",
    "R22npmuNnAlm" to "VBwObbnu9Z2PgdKVS",
    "RIsor1V85WbjA" to "UpuX2Gv4JmhlqrOQXYO1h",
    "S3wX241M0r7dtme" to "PHItXI2rHo1PqtpOX4KK",
    "SVteKkH3agn3HfStY" to "cF1xWB5ImMoIN",
    "T6TlZjUmR83SSjbLrA" to "kpyZFH47sM",
    "UmorjzOdXluhk2" to "dBBQHaN9SQjIXvQXs",
    "X8JK6Afqhu3Jnzb1WcuD" to "RBGct8lPrMjwXz9E9keyP8Lap",
    "XsWJYGAdKRv0cKLyNiHqk" to "a3q0xL0tOys7AYm",
    "XxI9Vaz7yJV4E1n" to "XdYW9agkaMt57pXhvXwUbYLenk",
    "bU2em0LRuS4u53QWXuuK" to "zysnOrXD4xAy4y3lXn7SWv7meHHXV",
    "cZSAj6Yk6k2hoQSAAr0pYx9S" to "lQdHGtzQMb9r5SKmJO7",
    "dumwb6g03n1L1jCMzP9" to "gSl3lpZ94A9Uol",
    "e7kYwfpmdAKwqffy3DHfqSmX" to "cgKXR1bflrjSEYLSc33tnY",
    "fkQ3p3udaQCrDLpFpQUM2PoTI" to "jbdJRbhjHiCESi70ysnXR",
    "fu2rtCCigf7Xb3nmMK7yTDWm" to "BD0LGlGrOtthbPRW1ymxtgX",
    "i31xkztVRqgXM6VmkhJG3j1ad1OM" to "kvShAXU1osZN9c5TRUk1s9Ra",
    "jKmfyue9uxluWGPwaMZ" to "rUSHeTd34A264ZniRr7zKP",
    "kHCf7TXmMVX5vxaPS" to "excOttz4Eg6G3r6gNFdYGHAwjq9HA",
    "mRNWiSrsK565ZtCunmotpr" to "mEubxYqe4NybmDImCMhCEc",
    "n4PP3LbBEB9lzb" to "EXa6WYSOhd2TM9roSpEaCZX",
    "naks8ZxpaWirE" to "U4f8CFClTJ",
    "oQcyEm0ip6kPEdWWSQwBH1uEgiSl" to "lrae2ZyXopxHDhV3RJ",
    "qBlsmBnzmgtZe0gU3u2b" to "KvhtkjoKLJUJwLo6cifLdusgVhU0",
    "qsNmvj5VLDnsPcq4Ge" to "ZyE26dMIInzcD",
    "rNimljjbL3" to "UpuX2Gv4JmhlqrOQXYO1h",
    "rkhpNkl4D1" to "CH9EifraV8LkeHETv7",
    "rlRt8GlCrM" to "BAw0FlFW2U5f3s5Jcjst",
    "rvL0E3ZQVo9XE" to "XIFrFkFhxxnE7ZgRB7M7MQUSPZf79",
    "u6kWpMmoNHeAi5BeY9jj" to "OrE7a3FC92tB46mr0",
    "uP3MjWikAhbpaogvi8rIfV8OZg4pk" to "dMAUFBQcHqhKuupPoqhbW7G7XOu",
    "uXEn98dBZyHFNcs4SNt" to "ao8On8Krom6SAacULZ",
    "vWXwYhWM2HZN" to "bTGPFLgduHUk",
    "wU9F7hXH2h8KnHbCWy3Orm8APDQD" to "eoyis7fkOx",
    "wf4rpUdaEtZBdN8GZLUNU8T" to "NmElhTcGPTr9zdxZKGicU",
    "zb6WeGAkeFk01GxkRZTwjyHAD" to "gIZNwhK0m0EFcSnyIMa6ljaND40s6",
)

// Niagara 1.16.41 build 1648 was obfuscated separately from build 1647.
private val names41Build1648 = mapOf(
    "BLDdEWAqgmSgtBKrBHAE" to "pbC0KM1ozvSjik3yC",
    "C07CQRD69zoXzbLCDIVboCy" to "kesjefDTvu",
    "CGIzpDMt4IosrEXJSXs" to "drT4lgVhsvEHKUoA0RyEmnYA",
    "DXrRefnGncAQzaLktSL" to "br2sUzklSK98cnsMNGcZbV9Wof7B",
    "DwJZVMROBU3p2KDNJ9D" to "YXdCaOr5BGPiOi80xfsoJ79ZNved",
    "F0o2ptD8ZHQLbx1bWQj" to "mpdF4TIRMAox1P",
    "F0zsLmDyNP46xTEokim0" to "XwMUOd0DZ8B7coudcxxtT0Alx5",
    "H6XY97VfBd" to "rrGsUG11DV35POLULdcxe",
    "I60ZWJ2JJQswp5ncJqdmpckTw" to "LpXm81LQfBLqXHcv839n",
    "JEUXUvcuL2jZkaA3lVI" to "lotIxwozTj2D30OW45WqHqK",
    "JgVnxRSDpXD" to "O5Htojw4gH48xWoBAZB35PH2",
    "L9Z5UBTfh8XASMAYBb" to "CtnzqOnsfA0",
    "Oi8EEimW6PCnY9wobOiEmnRL" to "ZdT3OEm6THh",
    "QkO0iYBXnHfGs" to "nWDXYEOfAkZRUyj1yR",
    "R22npmuNnAlm" to "vog1m9CoNT6OtP",
    "RIsor1V85WbjA" to "sA7TqxZJWI2c7ACEnhQS",
    "S3wX241M0r7dtme" to "nrIjgC3qXx8VYwKz2zxq",
    "SVteKkH3agn3HfStY" to "jFexEPid7ouIyt",
    "T6TlZjUmR83SSjbLrA" to "plSuexlaFKC1m09smvkX5QctGn9EC",
    "UmorjzOdXluhk2" to "RZzovgGVaCqVtbnNPPX",
    "X8JK6Afqhu3Jnzb1WcuD" to "QNPcmmWJN5",
    "XsWJYGAdKRv0cKLyNiHqk" to "lz6xUmSp015f",
    "XxI9Vaz7yJV4E1n" to "UGbctH9DvjHYkv1lxl",
    "bU2em0LRuS4u53QWXuuK" to "f2w4Ir2KidydcdbfEkBd",
    "cZSAj6Yk6k2hoQSAAr0pYx9S" to "ay3DQxExCw0ZDC",
    "dumwb6g03n1L1jCMzP9" to "FjI0YzJfw5ZqvvfWKi8",
    "e7kYwfpmdAKwqffy3DHfqSmX" to "zCJIPR7VyQ",
    "fkQ3p3udaQCrDLpFpQUM2PoTI" to "bEhtu8BEhhG7KcVVxb9udEIsBV1hL",
    "fu2rtCCigf7Xb3nmMK7yTDWm" to "drT4lgVhsvEHKUoA0RyEmnYA",
    "i31xkztVRqgXM6VmkhJG3j1ad1OM" to "JWWiDf6Tu5IRYtrS1IJsDqcDnq",
    "jKmfyue9uxluWGPwaMZ" to "W8fH3pf5xIgtyxjsZQQv",
    "kHCf7TXmMVX5vxaPS" to "DDd4JRqv2LEcsu",
    "mRNWiSrsK565ZtCunmotpr" to "HZD5bhs8aNEkrHGnEgT7oHfXucEXK",
    "n4PP3LbBEB9lzb" to "erD9Mp861uIaK1cdmGHj1Ql",
    "naks8ZxpaWirE" to "ZtjhhPTUp2Fh6ijndfxFli3",
    "oQcyEm0ip6kPEdWWSQwBH1uEgiSl" to "TpIZfl2oomiXKI0",
    "qBlsmBnzmgtZe0gU3u2b" to "eRsBDJJb6abTPeTmNN",
    "qsNmvj5VLDnsPcq4Ge" to "GetyclnATTyeU6WlCyMWukr4",
    "rNimljjbL3" to "sA7TqxZJWI2c7ACEnhQS",
    "rkhpNkl4D1" to "COWY0BzlMzYrY",
    "rlRt8GlCrM" to "y378Cf9WGBrjD9MJKE3euFgrAIB2Q",
    "rvL0E3ZQVo9XE" to "bfDFvhFdm8SpeZyr",
    "u6kWpMmoNHeAi5BeY9jj" to "lIHNxaRq3IcyregODT6GUtui9yOQ",
    "uP3MjWikAhbpaogvi8rIfV8OZg4pk" to "bKkXZhHrZGE0hCYeVLb7Ci",
    "uXEn98dBZyHFNcs4SNt" to "uMg5lXQAuxXzaPpsjuTRCvPcaSQ",
    "vWXwYhWM2HZN" to "CTmPTqXQ6bMDZ9xjYKvKEmTn0td",
    "wU9F7hXH2h8KnHbCWy3Orm8APDQD" to "Bl8dNzCYDJ8",
    "wf4rpUdaEtZBdN8GZLUNU8T" to "SBM3uBpR27X7Rve",
    "zb6WeGAkeFk01GxkRZTwjyHAD" to "CpF9Y7jVSqnrHM7otDeAMeIAH7pH6",
)

private val names42 = mapOf(
    "BLDdEWAqgmSgtBKrBHAE" to "mXc6oolrKnBRQ4MO1W",
    "C07CQRD69zoXzbLCDIVboCy" to "JFtEWnAKkwVEAaAtxUyf1j9oonJM",
    "CGIzpDMt4IosrEXJSXs" to "B45skAjrro17HkZV7CDn",
    "DXrRefnGncAQzaLktSL" to "nOjcFmE44GmQ3Mlm",
    "DwJZVMROBU3p2KDNJ9D" to "vu3lyjIbiYlyCT7ea7Sv",
    "F0o2ptD8ZHQLbx1bWQj" to "dhy4UG0x4t6OVOl7mWaFfva6z0",
    "F0zsLmDyNP46xTEokim0" to "Y15kXHvZZc5R6U5yn8eVX8b",
    "H6XY97VfBd" to "doVHEeDG7DEskEPNUy05",
    "I60ZWJ2JJQswp5ncJqdmpckTw" to "fCv011D5GyxUnjFqtI",
    "JEUXUvcuL2jZkaA3lVI" to "sRXNgpLKix8TFbtCVl8NaMmf72l",
    "JgVnxRSDpXD" to "cn2CsQeZazjW",
    "L9Z5UBTfh8XASMAYBb" to "uxhJ6TNa6c4KQ9xhUCe17RKz1",
    "Oi8EEimW6PCnY9wobOiEmnRL" to "T5DN9Zm5y1",
    "QkO0iYBXnHfGs" to "xqsc6kXFsNFyKs",
    "R22npmuNnAlm" to "Ie1DenQ09xJIHfCFXgchk",
    "RIsor1V85WbjA" to "ycf9IbjbARlnEFj44",
    "S3wX241M0r7dtme" to "GkHDGs7OGhUnx",
    "SVteKkH3agn3HfStY" to "g8lkne1j634OQrl6",
    "T6TlZjUmR83SSjbLrA" to "v43fjOrfUkD6H",
    "UmorjzOdXluhk2" to "yXYTzJn5L64hWphCGKibYjA9dy",
    "X8JK6Afqhu3Jnzb1WcuD" to "dbnsLnmaT4zhbubYMe2",
    "XsWJYGAdKRv0cKLyNiHqk" to "YTDuG2JqRouIM",
    "XxI9Vaz7yJV4E1n" to "JUIp1npaP3qD3k44Mc",
    "bU2em0LRuS4u53QWXuuK" to "hi56Rc8ne0V1pwmO",
    "cZSAj6Yk6k2hoQSAAr0pYx9S" to "YTGjNiVqAXc4yH3Zfw2825g",
    "dumwb6g03n1L1jCMzP9" to "f8V8W0YX0thtyYGMV7XHs9AaqIzr",
    "e7kYwfpmdAKwqffy3DHfqSmX" to "XfdInx8xnrWk",
    "fkQ3p3udaQCrDLpFpQUM2PoTI" to "KnU0NiQQHloE",
    "fu2rtCCigf7Xb3nmMK7yTDWm" to "B45skAjrro17HkZV7CDn",
    "i31xkztVRqgXM6VmkhJG3j1ad1OM" to "W49mwOQysxW",
    "jKmfyue9uxluWGPwaMZ" to "CqU3qSvD0aX3cQY0qdMrr",
    "kHCf7TXmMVX5vxaPS" to "ySvDch8nPf1BqRrfIj",
    "mRNWiSrsK565ZtCunmotpr" to "ztnGKztRBPpOgb",
    "n4PP3LbBEB9lzb" to "y04oWkyroK4S",
    "naks8ZxpaWirE" to "FIFphyoIoEslhXFA",
    "oQcyEm0ip6kPEdWWSQwBH1uEgiSl" to "UtwKz6mDmRaSZHrQdjMk",
    "qBlsmBnzmgtZe0gU3u2b" to "kClul7nAoo",
    "qsNmvj5VLDnsPcq4Ge" to "Tvp5kuputGEfUk9Pqs",
    "rNimljjbL3" to "ycf9IbjbARlnEFj44",
    "rkhpNkl4D1" to "jUf72n9kcvzpDWmqq39SnYwa8",
    "rlRt8GlCrM" to "x2tZg9gkx3cm8cXrV",
    "rvL0E3ZQVo9XE" to "lJS673K9v37a2IxiITTBnfM3Wi",
    "u6kWpMmoNHeAi5BeY9jj" to "bWgK2sJ5xQUCCYxsowV4WITfP6Zv",
    "uP3MjWikAhbpaogvi8rIfV8OZg4pk" to "rkShblipTaioWKUhICCxwHd",
    "uXEn98dBZyHFNcs4SNt" to "Vm9Dv45vO2V",
    "vWXwYhWM2HZN" to "LSdcEe7Y7PxQK9z2zjsDz",
    "wU9F7hXH2h8KnHbCWy3Orm8APDQD" to "kMzLGW059mVnSRu4wSSMUBb5",
    "wf4rpUdaEtZBdN8GZLUNU8T" to "vGSy80uYzt",
    "zb6WeGAkeFk01GxkRZTwjyHAD" to "ywgWreboke538Ks7pPQD",
)

private val names43 = mapOf(
    "BLDdEWAqgmSgtBKrBHAE" to "ORnPOMBjLvDu9LGGeLWKbNXZs",
    "C07CQRD69zoXzbLCDIVboCy" to "PcJe5C1oJsHJibIl",
    "CGIzpDMt4IosrEXJSXs" to "BZGwWkxefrRnlFKUqCiw26",
    "DXrRefnGncAQzaLktSL" to "AgHr1gCBvMjHe3mc9RReeXhWxi",
    "DwJZVMROBU3p2KDNJ9D" to "z2Upf4b6kcMnC",
    "F0o2ptD8ZHQLbx1bWQj" to "TivKIlkx3S4hkNJ",
    "F0zsLmDyNP46xTEokim0" to "ucBleAtEubPzNRgcomDCzjR4r",
    "H6XY97VfBd" to "gLL8dFeQuzf9DGxay2NQVII",
    "I60ZWJ2JJQswp5ncJqdmpckTw" to "Vih3XqxSyfQ2L0lAacgG0f9s",
    "JEUXUvcuL2jZkaA3lVI" to "uRTbEMHZwhlJsdsjsIkmUkoBv",
    "JgVnxRSDpXD" to "UQI0BTIqga54Wd",
    "L9Z5UBTfh8XASMAYBb" to "wNfkDaar1NLJ1Knq0",
    "Oi8EEimW6PCnY9wobOiEmnRL" to "l18C9d86kvmT1",
    "QkO0iYBXnHfGs" to "wCi9gEhq8Y6y8Nyax18zbGyq",
    "R22npmuNnAlm" to "qCjwBbew97PTSP3AY8",
    "RIsor1V85WbjA" to "F9yy0dfgL1",
    "S3wX241M0r7dtme" to "I7hgrHHrZu3XXs7T3H5hFo4B",
    "SVteKkH3agn3HfStY" to "S1ZQxuzEdlCMXbRR",
    "T6TlZjUmR83SSjbLrA" to "KfYxzRsos5hPqzdpRX",
    "UmorjzOdXluhk2" to "r9YOHpdfzs13Ei",
    "X8JK6Afqhu3Jnzb1WcuD" to "h1MTiOJBogkZX7wFR8VXBzaXp",
    "XsWJYGAdKRv0cKLyNiHqk" to "yYOcySFhO8niChk4m",
    "XxI9Vaz7yJV4E1n" to "yKdWFEgWW1UvswMQtWWad",
    "bU2em0LRuS4u53QWXuuK" to "loduf9DRd5M",
    "cZSAj6Yk6k2hoQSAAr0pYx9S" to "HS2DYRclbabZ4pAjnVxS",
    "dumwb6g03n1L1jCMzP9" to "X2jWay03clWM",
    "e7kYwfpmdAKwqffy3DHfqSmX" to "TLILszQdil422Vw844lFhi",
    "fkQ3p3udaQCrDLpFpQUM2PoTI" to "KnD7ZvRC5f",
    "fu2rtCCigf7Xb3nmMK7yTDWm" to "BZGwWkxefrRnlFKUqCiw26",
    "i31xkztVRqgXM6VmkhJG3j1ad1OM" to "ucV5gZaGjTEZD4XU6wAALoQUWHSpM",
    "jKmfyue9uxluWGPwaMZ" to "DJLfhnGczqZuClfWJB4eFU",
    "kHCf7TXmMVX5vxaPS" to "BxLfjilQqRo367I1GooeViARbDsyP",
    "mRNWiSrsK565ZtCunmotpr" to "w2Dt2Hrvshbp3tAzSdTqa8JQR5",
    "n4PP3LbBEB9lzb" to "ILY1J2XXwtCc9cVOTb",
    "naks8ZxpaWirE" to "nYK437XtPljES",
    "oQcyEm0ip6kPEdWWSQwBH1uEgiSl" to "lSu0MVM6T2",
    "qBlsmBnzmgtZe0gU3u2b" to "B6wbkRvNqBZ",
    "qsNmvj5VLDnsPcq4Ge" to "Qst7afzNGVY0oSyN65djBr7",
    "rNimljjbL3" to "F9yy0dfgL1",
    "rkhpNkl4D1" to "r7mLLpTtymIknTUOWC8enpJHvU",
    "rlRt8GlCrM" to "r7X2X0LHsn6AvzDwYqEEHIiU",
    "rvL0E3ZQVo9XE" to "RIm4sKliQAfVDmYZrDpA",
    "u6kWpMmoNHeAi5BeY9jj" to "utWClU7eZ2",
    "uP3MjWikAhbpaogvi8rIfV8OZg4pk" to "TRZVpmdQyb3U9j2ua3cYGmsT",
    "uXEn98dBZyHFNcs4SNt" to "UF9uzQrkjDnJ8R3Nd",
    "vWXwYhWM2HZN" to "JlVXYXsQgLHFjmvNY6gHni7d",
    "wU9F7hXH2h8KnHbCWy3Orm8APDQD" to "HEGhPwFzenUDIcV2",
    "wf4rpUdaEtZBdN8GZLUNU8T" to "rWfNHGorpKis4U5K1z",
    "zb6WeGAkeFk01GxkRZTwjyHAD" to "eUdBaWQtYrj2YrTa",
)

private val identifier = Regex("[A-Za-z0-9_]+")

internal class FolderBindings(
    val names: Map<String, String>, val databaseReader: String,
    val folderContents: String = names.getValue("DXrRefnGncAQzaLktSL"),
    val appListReader: String = names.getValue("CGIzpDMt4IosrEXJSXs"),
    val feedChanged: String = names.getValue("i31xkztVRqgXM6VmkhJG3j1ad1OM")
) {
    fun name(value: String): String = identifier.replace(value) { names[it.value] ?: it.value }
}

internal val folderBindingsByCode = mapOf(
    "1644" to FolderBindings(names38, "jWvXewWdTvbuXsq9m9mUy"),
    "1645" to FolderBindings(names39, "aYPVRbn04J9qv"),
    "1646" to FolderBindings(names40, "MvWg2UJfvpqZ1TQACM1oNW7w1gG", "h2x83uHUmFV6"),
    "1647" to FolderBindings(names41, databaseReader = "CLCSKo3Km8Ja3",
        folderContents = "mqmtd1Z1vCEyQEi", appListReader = "CLCSKo3Km8Ja3",
        feedChanged = "gIZNwhK0m0EFcSnyIMa6ljaND40s6"),
    "1648" to FolderBindings(names41Build1648, databaseReader = "br2sUzklSK98cnsMNGcZbV9Wof7B",
        folderContents = "drT4lgVhsvEHKUoA0RyEmnYA", appListReader = "SDJY2p4xcOxpOtax5v7",
        feedChanged = "CpF9Y7jVSqnrHM7otDeAMeIAH7pH6"),
    "1650" to FolderBindings(names43, databaseReader = "BxLfjilQqRo367I1GooeViARbDsyP",
        folderContents = "BZGwWkxefrRnlFKUqCiw26", appListReader = "sbM8DU8krpBGOdRA81dQqan1Puec",
        feedChanged = "eUdBaWQtYrj2YrTa"),
    "1649" to FolderBindings(names42, databaseReader = "nOjcFmE44GmQ3Mlm",
        folderContents = "B45skAjrro17HkZV7CDn", appListReader = "UPR1N9673py9rlELea6wMS",
        feedChanged = "ywgWreboke538Ks7pPQD"),
)

// Bind only our injected folder extension to the new host. Its continuation directly
// inherits a host class, while the folder repositories and settings use reflection.
internal fun BytecodePatchContext.bindFolderExtension(bindings: FolderBindings) {
    val pkg = "Lca/mlkem/niagara/"
    val rewrite = DexRewriter(object : RewriterModule() {
        override fun getTypeRewriter(rewriters: Rewriters): Rewriter<String> = Rewriter(bindings::name)
    })
    val classes = mutableListOf<String>()
    classDefForEach { if (it.type.startsWith(pkg)) classes.add(it.type) }
    check(pkg + "NativeContinuation;" in classes)
    for (type in classes) {
        val cls = mutableClassDefBy(type)
        cls.superclass?.let { cls.setSuperClass(bindings.name(it)) }
        for (field in cls.fields) {
            val constant = field.initialValue as? MutableStringEncodedValue ?: continue
            constant.setValue(bindings.name(constant.value))
        }
        for (old in cls.methods.toList()) {
            val method = MutableMethod(rewrite.methodRewriter.rewrite(old))
            if (type == pkg + "NativeContinuation;") method.setName(bindings.name(old.name))
            val instructions = method.implementation?.instructions.orEmpty()
            instructions.forEachIndexed { index, instruction ->
                val ref = (instruction as? ReferenceInstruction)?.reference as? StringReference
                if (ref != null && instruction is OneRegisterInstruction) {
                    // These reflected methods shared names with unrelated members in 1.16.37.
                    val mapped = when {
                        type == pkg + "NativeBridge;" && old.name == "persisted" &&
                            ref.string == "kHCf7TXmMVX5vxaPS" -> bindings.databaseReader
                        type == pkg + "NativeBridge;" && old.name == "contents" &&
                            ref.string == "DXrRefnGncAQzaLktSL" -> bindings.folderContents
                        type == pkg + "NativeBridge;" && old.name == "apps" &&
                            ref.string == "CGIzpDMt4IosrEXJSXs" -> bindings.appListReader
                        else -> bindings.name(ref.string)
                    }
                    if (mapped != ref.string) {
                        val string = ImmutableStringReference(mapped)
                        val updated = when (instruction.opcode) {
                            Opcode.CONST_STRING -> BuilderInstruction21c(Opcode.CONST_STRING, instruction.registerA, string)
                            Opcode.CONST_STRING_JUMBO -> BuilderInstruction31c(Opcode.CONST_STRING_JUMBO, instruction.registerA, string)
                            else -> error("Unexpected folder extension string instruction")
                        }
                        method.replaceInstruction(index, updated)
                    }
                }
            }
            cls.methods.remove(old)
            cls.methods.add(method)
        }
    }
}

LOCAL_PATH := $(call my-dir)

include $(CLEAR_VARS)

LOCAL_MODULE    := NativeImageProcessor
LOCAL_SRC_FILES := NativeImageProcessor.cpp

include $(BUILD_SHARED_LIBRARY)

# Argon2 — built directly from the phc-winner-argon2 reference C implementation
# and the Signal/Molly JNI wrapper. Building in-tree ensures the library is
# compiled with APP_SUPPORT_FLEXIBLE_PAGE_SIZES=true (Application.mk), which
# adds -Wl,-z,max-page-size=16384 and fixes the 16 KB alignment requirement
# for Android 15+ / Play Store. The im.molly:argon2 AAR was not built with
# this flag, which is why it was replaced.
include $(CLEAR_VARS)

ARGON2_SRC := $(LOCAL_PATH)/argon2/src

LOCAL_MODULE     := argon2
LOCAL_C_INCLUDES := $(LOCAL_PATH)/argon2/include \
                    $(LOCAL_PATH)
LOCAL_CFLAGS     += -Wall
ifeq ($(APP_OPTIM),release)
LOCAL_LDLIBS     += -Wl,--build-id=none
endif

LOCAL_SRC_FILES  := org_signal_argon2_Argon2Native.c \
                    $(ARGON2_SRC)/blake2/blake2b.c \
                    $(ARGON2_SRC)/argon2.c \
                    $(ARGON2_SRC)/core.c \
                    $(ARGON2_SRC)/encoding.c \
                    $(ARGON2_SRC)/genkat.c \
                    $(ARGON2_SRC)/ref.c \
                    $(ARGON2_SRC)/thread.c

include $(BUILD_SHARED_LIBRARY)

# Velo: language recognition for the offline translation — fastText 0.9.2 (MIT, fasttext/) and
# a small JNI bridge. The model (lid.176.ftz) is in the assets.
include $(CLEAR_VARS)

FASTTEXT_SRC := fasttext

LOCAL_MODULE     := velolangid
LOCAL_C_INCLUDES := $(LOCAL_PATH)
LOCAL_CPPFLAGS   += -std=c++17 -O2
ifeq ($(APP_OPTIM),release)
LOCAL_LDLIBS     += -Wl,--build-id=none
endif

LOCAL_SRC_FILES  := velo_langid.cpp \
                    $(FASTTEXT_SRC)/args.cc \
                    $(FASTTEXT_SRC)/autotune.cc \
                    $(FASTTEXT_SRC)/densematrix.cc \
                    $(FASTTEXT_SRC)/dictionary.cc \
                    $(FASTTEXT_SRC)/fasttext.cc \
                    $(FASTTEXT_SRC)/loss.cc \
                    $(FASTTEXT_SRC)/matrix.cc \
                    $(FASTTEXT_SRC)/meter.cc \
                    $(FASTTEXT_SRC)/model.cc \
                    $(FASTTEXT_SRC)/productquantizer.cc \
                    $(FASTTEXT_SRC)/quantmatrix.cc \
                    $(FASTTEXT_SRC)/utils.cc \
                    $(FASTTEXT_SRC)/vector.cc

include $(BUILD_SHARED_LIBRARY)

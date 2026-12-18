"""Expected feature, action and Android destination, independent of runtime JSON."""
FEATURES = {
    'kiosk_learning': ('open_kiosk_course', 'learning.kiosk'),
    'hospital_guide': ('open_guide_home', 'guides.home'),
    'screen_help': ('open_screen_help', 'guides.screen'),
    'phone_basics': ('open_phone_basics', 'learning.basics'),
    'camera_course': ('open_camera_course', 'learning.camera'),
    'chat_basics': ('open_chat_basics', 'learning.chat'),
    'chat_advanced': ('open_chat_advanced', 'learning.sharing'),
    'video_course': ('open_video_course', 'learning.video'),
    'sign_course': ('open_sign_course', 'learning.icons'),
    'sign_quiz': ('open_sign_quiz', 'learning.quiz'),
    **{f'settings_{key}': (f'guide_{key}', f'settings.{key}')
       for key in ('font', 'size', 'brightness', 'sound', 'timeout', 'wifi', 'bluetooth')},
}
ACTIVE = {action for action, target in FEATURES.values()}
INACTIVE = {'open_learning_home', 'start_ddocdoc_companion'}

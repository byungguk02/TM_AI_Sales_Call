import whisper
import tempfile
import os
import traceback
from flask import Flask, request, jsonify

app = Flask(__name__)

print("Whisper 모델 로딩 중... (최초 1회만)")
model = whisper.load_model("small")
print("Whisper 모델 로딩 완료!")

@app.route('/transcribe', methods=['POST'])
def transcribe():
    if 'file' not in request.files:
        return jsonify({'ok': False, 'error': '파일이 없습니다.'}), 400

    file = request.files['file']
    suffix = os.path.splitext(file.filename)[1] if file.filename else '.wav'

    with tempfile.NamedTemporaryFile(suffix=suffix, delete=False) as tmp:
        file.save(tmp.name)
        tmp_path = tmp.name

    try:
        result = model.transcribe(tmp_path, language='ko')
        text = result['text'].strip()
        return jsonify({'ok': True, 'text': text})
    except Exception as e:
        traceback.print_exc()
        return jsonify({'ok': False, 'error': str(e)}), 500
    finally:
        if os.path.exists(tmp_path):
            os.unlink(tmp_path)

@app.route('/health', methods=['GET'])
def health():
    return jsonify({'status': 'ok', 'model': 'whisper-small'})

if __name__ == '__main__':
    app.run(host='0.0.0.0', port=8765, debug=False)

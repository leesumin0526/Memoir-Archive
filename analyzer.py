from PIL import Image

@app.route('/analyze', methods=['POST'])
def analyze():
    if 'image' not in request.files:
        return jsonify({'error': 'No image'}), 400

    image_file = request.files['image']
    print("파일 이름:", image_file.filename)
    print("Content-Type:", image_file.content_type)

    try:
        image = Image.open(image_file.stream)
        print("이미지 열기 성공")

        result = {
            "subject": "math",
            "keywords": ["equation", "graph", "integral"]
        }
        return jsonify(result)
    except Exception as e:
        print("Flask 서버 오류:", e)
        return jsonify({'error': str(e)}), 500